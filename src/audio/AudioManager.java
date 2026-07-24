import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Small Java Sound music engine with loop playback, graceful device failure,
 * mute support, and short fade transitions. It uses only JDK APIs.
 */
final class AudioManager implements AutoCloseable {
    private static final float SILENT_DB = -48.0f;
    private static final int FADE_STEPS = 12;
    private static final long FADE_STEP_MILLIS = 24L;

    private final Object lock = new Object();
    private final AtomicLong requestVersion = new AtomicLong();
    private final ExecutorService worker;

    private volatile boolean muted;
    private volatile boolean closed;
    private volatile LoopAudioTrack requestedTrack;
    private LoopAudioTrack pendingTrack;
    private Clip activeClip;
    private LoopAudioTrack activeTrack;

    AudioManager() {
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "ArcaneAngler-Music");
            thread.setDaemon(true);
            return thread;
        };
        worker = Executors.newSingleThreadExecutor(factory);
    }

    void playLoop(LoopAudioTrack track) {
        Objects.requireNonNull(track, "track");
        requestedTrack = track;
        if (closed || muted) return;

        synchronized (lock) {
            if (track == pendingTrack) return;
            if (track == activeTrack && activeClip != null && activeClip.isOpen()
                    && activeClip.isRunning()) return;
            pendingTrack = track;
        }

        long version = requestVersion.incrementAndGet();
        worker.execute(() -> transitionTo(track, version));
    }

    void stopLoop() {
        requestedTrack = null;
        synchronized (lock) {
            pendingTrack = null;
        }
        long version = requestVersion.incrementAndGet();
        if (!closed) worker.execute(() -> stopActive(version, false));
    }

    void setMuted(boolean value) {
        muted = value;
        long version = requestVersion.incrementAndGet();
        if (value) {
            worker.execute(() -> stopActive(version, true));
        } else {
            LoopAudioTrack track = requestedTrack;
            if (track != null) {
                synchronized (lock) { pendingTrack = track; }
                worker.execute(() -> transitionTo(track, version));
            }
        }
    }

    boolean toggleMuted() {
        setMuted(!muted);
        return muted;
    }

    boolean isMuted() {
        return muted;
    }

    LoopAudioTrack requestedTrack() {
        return requestedTrack;
    }

    private void transitionTo(LoopAudioTrack track, long version) {
        if (closed || muted || requestVersion.get() != version) return;
        stopActive(version, false);
        if (closed || muted || requestVersion.get() != version) return;

        Clip clip = null;
        try {
            clip = loadClip(track.resourcePath());
            setGain(clip, SILENT_DB);
            clip.setFramePosition(0);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            clip.start();

            synchronized (lock) {
                if (closed || muted || requestVersion.get() != version) {
                    clip.stop();
                    clip.close();
                    return;
                }
                activeClip = clip;
                activeTrack = track;
                if (pendingTrack == track) pendingTrack = null;
            }
            fade(clip, SILENT_DB, track.gainDb(), version);
        } catch (Exception exception) {
            synchronized (lock) {
                if (pendingTrack == track) pendingTrack = null;
            }
            if (clip != null) {
                try { clip.close(); } catch (Exception ignored) { }
            }
            System.err.println("[Audio] Loop tidak dapat diputar " + track.resourcePath()
                    + ": " + exception.getMessage());
        }
    }

    private void stopActive(long version, boolean immediate) {
        Clip clip;
        synchronized (lock) {
            clip = activeClip;
            activeClip = null;
            activeTrack = null;
        }
        if (clip == null) return;

        try {
            if (!immediate && clip.isOpen() && clip.isRunning()) {
                float current = currentGain(clip, -10.0f);
                fade(clip, current, SILENT_DB, version);
            }
        } finally {
            try { clip.stop(); } catch (Exception ignored) { }
            try { clip.flush(); } catch (Exception ignored) { }
            try { clip.close(); } catch (Exception ignored) { }
        }
    }

    private Clip loadClip(String resourcePath) throws Exception {
        InputStream raw = AudioManager.class.getResourceAsStream(resourcePath);
        if (raw == null) throw new IllegalArgumentException("Resource tidak ditemukan");

        try (BufferedInputStream buffered = new BufferedInputStream(raw);
             AudioInputStream original = AudioSystem.getAudioInputStream(buffered)) {
            AudioFormat source = original.getFormat();
            AudioFormat target = source;
            AudioInputStream playable = original;

            if (source.getEncoding() != AudioFormat.Encoding.PCM_SIGNED) {
                target = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                        source.getSampleRate(), 16, source.getChannels(),
                        source.getChannels() * 2, source.getSampleRate(), false);
                playable = AudioSystem.getAudioInputStream(target, original);
            }

            DataLine.Info info = new DataLine.Info(Clip.class, target);
            Clip clip = (Clip) AudioSystem.getLine(info);
            clip.open(playable);
            if (playable != original) playable.close();
            return clip;
        }
    }

    private void fade(Clip clip, float from, float to, long version) {
        if (!supportsGain(clip)) return;
        for (int step = 0; step <= FADE_STEPS; step++) {
            if (closed || requestVersion.get() != version || !clip.isOpen()) return;
            float ratio = step / (float) FADE_STEPS;
            setGain(clip, from + (to - from) * ratio);
            try {
                Thread.sleep(FADE_STEP_MILLIS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private boolean supportsGain(Clip clip) {
        return clip != null && clip.isControlSupported(FloatControl.Type.MASTER_GAIN);
    }

    private float currentGain(Clip clip, float fallback) {
        if (!supportsGain(clip)) return fallback;
        return ((FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN)).getValue();
    }

    private void setGain(Clip clip, float gainDb) {
        if (!supportsGain(clip)) return;
        FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float clamped = Math.max(control.getMinimum(), Math.min(control.getMaximum(), gainDb));
        control.setValue(clamped);
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        requestVersion.incrementAndGet();
        synchronized (lock) {
            if (activeClip != null) {
                try { activeClip.stop(); } catch (Exception ignored) { }
                try { activeClip.close(); } catch (Exception ignored) { }
                activeClip = null;
                activeTrack = null;
                pendingTrack = null;
            }
        }
        worker.shutdownNow();
    }
}

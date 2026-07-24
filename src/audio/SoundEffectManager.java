import javax.sound.sampled.*;
import java.awt.GraphicsEnvironment;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * Polyphonic Java Sound engine for short original sound effects.
 * Samples are decoded once, cached in memory, and played on daemon workers.
 */
final class SoundEffectManager implements AutoCloseable {
    private static final int MAX_ACTIVE_CLIPS = 16;

    private static final class Sample {
        final AudioFormat format;
        final byte[] pcm;

        Sample(AudioFormat format, byte[] pcm) {
            this.format = format;
            this.pcm = pcm;
        }
    }

    private final Map<SoundEffect, Sample> cache = Collections.synchronizedMap(new EnumMap<>(SoundEffect.class));
    private final Map<SoundEffect, Long> lastPlayed = Collections.synchronizedMap(new EnumMap<>(SoundEffect.class));
    private final Set<Clip> activeClips = Collections.synchronizedSet(new HashSet<>());
    private final ExecutorService workers;
    private final boolean unavailable;

    private volatile boolean muted;
    private volatile boolean closed;

    SoundEffectManager() {
        unavailable = GraphicsEnvironment.isHeadless();
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "ArcaneAngler-SFX");
            thread.setDaemon(true);
            return thread;
        };
        workers = Executors.newFixedThreadPool(3, factory);
    }

    void play(SoundEffect effect) {
        if (effect == null || muted || closed || unavailable) return;
        long now = System.currentTimeMillis();
        synchronized (lastPlayed) {
            Long previous = lastPlayed.get(effect);
            if (previous != null && now - previous < effect.cooldownMillis) return;
            lastPlayed.put(effect, now);
        }
        workers.execute(() -> playNow(effect));
    }

    void setMuted(boolean value) {
        muted = value;
        if (value) stopAll();
    }

    boolean isMuted() {
        return muted;
    }

    boolean resourceExists(SoundEffect effect) {
        return effect != null && SoundEffectManager.class.getResource(effect.resourcePath) != null;
    }

    private void playNow(SoundEffect effect) {
        if (muted || closed) return;
        Clip clip = null;
        try {
            Sample sample = loadSample(effect);
            if (sample == null || muted || closed) return;

            synchronized (activeClips) {
                if (activeClips.size() >= MAX_ACTIVE_CLIPS) {
                    Clip oldest = activeClips.iterator().next();
                    closeClip(oldest);
                }
            }

            DataLine.Info info = new DataLine.Info(Clip.class, sample.format);
            clip = (Clip) AudioSystem.getLine(info);
            Clip managedClip = clip;
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP || event.getType() == LineEvent.Type.CLOSE) {
                    activeClips.remove(managedClip);
                    if (managedClip.isOpen()) managedClip.close();
                }
            });
            clip.open(sample.format, sample.pcm, 0, sample.pcm.length);
            applyGain(clip, effect.gainDb);
            activeClips.add(clip);
            clip.start();
        } catch (Exception exception) {
            if (clip != null) closeClip(clip);
            System.err.println("[Audio] SFX tidak dapat diputar " + effect.resourcePath
                    + ": " + exception.getMessage());
        }
    }

    private Sample loadSample(SoundEffect effect) throws Exception {
        Sample cached = cache.get(effect);
        if (cached != null) return cached;

        synchronized (cache) {
            cached = cache.get(effect);
            if (cached != null) return cached;

            InputStream raw = SoundEffectManager.class.getResourceAsStream(effect.resourcePath);
            if (raw == null) throw new IllegalArgumentException("Resource tidak ditemukan");

            try (BufferedInputStream buffered = new BufferedInputStream(raw);
                 AudioInputStream original = AudioSystem.getAudioInputStream(buffered)) {
                AudioFormat source = original.getFormat();
                AudioFormat target = source;
                AudioInputStream playable = original;
                if (source.getEncoding() != AudioFormat.Encoding.PCM_SIGNED
                        || source.getSampleSizeInBits() != 16) {
                    target = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            source.getSampleRate(), 16, source.getChannels(),
                            source.getChannels() * 2, source.getSampleRate(), false);
                    playable = AudioSystem.getAudioInputStream(target, original);
                }

                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = playable.read(buffer)) >= 0) {
                    if (read > 0) output.write(buffer, 0, read);
                }
                if (playable != original) playable.close();
                Sample sample = new Sample(target, output.toByteArray());
                cache.put(effect, sample);
                return sample;
            }
        }
    }

    private static void applyGain(Clip clip, float gainDb) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), gainDb)));
    }

    private void stopAll() {
        Clip[] clips;
        synchronized (activeClips) {
            clips = activeClips.toArray(new Clip[0]);
            activeClips.clear();
        }
        for (Clip clip : clips) closeClip(clip);
    }

    private static void closeClip(Clip clip) {
        if (clip == null) return;
        try { clip.stop(); } catch (Exception ignored) { }
        try { clip.flush(); } catch (Exception ignored) { }
        try { clip.close(); } catch (Exception ignored) { }
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        stopAll();
        workers.shutdownNow();
        cache.clear();
        lastPlayed.clear();
    }
}

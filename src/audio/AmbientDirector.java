import java.util.Objects;

/** Selects forest or sea ambience independently from the active music track. */
final class AmbientDirector implements AutoCloseable {
    private static final long CHECK_INTERVAL_NANOS = 250_000_000L;

    private final GamePanel panel;
    private final AudioManager audio;
    private long nextCheckNanos;
    private AmbientTrack requestedTrack;

    AmbientDirector(GamePanel panel, AudioManager audio) {
        this.panel = Objects.requireNonNull(panel);
        this.audio = Objects.requireNonNull(audio);
    }

    void update() {
        long now = System.nanoTime();
        if (now < nextCheckNanos) return;
        nextCheckNanos = now + CHECK_INTERVAL_NANOS;

        AmbientTrack next = trackFor(panel, System.currentTimeMillis());
        if (next == requestedTrack) return;
        requestedTrack = next;
        if (next == null) audio.stopLoop();
        else audio.playLoop(next);
    }

    void setMuted(boolean muted) {
        audio.setMuted(muted);
    }

    static AmbientTrack trackFor(GamePanel panel, long nowMillis) {
        if (!isMapContext(panel.currentState)) return null;
        if ("laut".equals(panel.selectedMap)) return seaTrack(nowMillis);
        if ("danau".equals(panel.selectedMap)) return AmbientTrack.FOREST_RIVER;
        return null;
    }

    private static boolean isMapContext(GamePanel.State state) {
        return switch (state) {
            case WALKING, CASTING, WAITING, MINIGAME, SHOW_FISH,
                    INVENTORY, FISH_SHOP, POISON_QTE -> true;
            default -> false;
        };
    }

    private static AmbientTrack seaTrack(long nowMillis) {
        long second = (nowMillis / 1000L) % 80L;
        if (second < 20) return AmbientTrack.SEA_DAWN;
        if (second < 40) return AmbientTrack.SEA_DAY;
        if (second < 60) return AmbientTrack.SEA_SUNSET;
        return AmbientTrack.SEA_NIGHT;
    }

    @Override
    public void close() {
        audio.close();
    }
}

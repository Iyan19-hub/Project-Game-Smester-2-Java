import java.util.Objects;

/** Selects an original loop according to UI state, map, and sea time-of-day. */
final class MusicDirector implements AutoCloseable {
    private static final long CHECK_INTERVAL_NANOS = 250_000_000L;

    private final GamePanel panel;
    private final AudioManager audio;
    private long nextCheckNanos;

    MusicDirector(GamePanel panel, AudioManager audio) {
        this.panel = Objects.requireNonNull(panel);
        this.audio = Objects.requireNonNull(audio);
    }

    void update() {
        long now = System.nanoTime();
        if (now < nextCheckNanos) return;
        nextCheckNanos = now + CHECK_INTERVAL_NANOS;
        audio.playLoop(trackFor(panel, System.currentTimeMillis()));
    }

    boolean toggleMuted() {
        return audio.toggleMuted();
    }

    boolean isMuted() {
        return audio.isMuted();
    }

    static MusicTrack trackFor(GamePanel panel, long nowMillis) {
        if (panel.currentState == GamePanel.State.FISH_SHOP) {
            return MusicTrack.DOCKSIDE_MARKET;
        }

        switch (panel.currentState) {
            case MAIN_MENU, CREDITS, MAP_GRAPH, UPGRADE_TREE, ALBUM -> {
                return MusicTrack.HARBOR_AFTERGLOW;
            }
            case INVENTORY -> {
                if ("laut".equals(panel.selectedMap)) return seaTrack(nowMillis);
                if ("danau".equals(panel.selectedMap)) return MusicTrack.RIVER_CANOPY;
                return MusicTrack.HARBOR_AFTERGLOW;
            }
            default -> {
                if ("laut".equals(panel.selectedMap)) return seaTrack(nowMillis);
                return MusicTrack.RIVER_CANOPY;
            }
        }
    }

    private static MusicTrack seaTrack(long nowMillis) {
        long second = (nowMillis / 1000L) % 80L;
        if (second < 20) return MusicTrack.SEA_FIRST_LIGHT;
        if (second < 40) return MusicTrack.BLUEWATER_CRUISE;
        if (second < 60) return MusicTrack.CORAL_SUNSET;
        return MusicTrack.MOONLIT_DEPTHS;
    }

    @Override
    public void close() {
        audio.close();
    }
}

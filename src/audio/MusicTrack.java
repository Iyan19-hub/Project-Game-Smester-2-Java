/** Original melancholic background-music resources bundled with Arcane Angler. */
enum MusicTrack implements LoopAudioTrack {
    HARBOR_AFTERGLOW("/audio/harbor_afterglow.wav", -10.0f),
    RIVER_CANOPY("/audio/river_canopy.wav", -10.5f),
    SEA_FIRST_LIGHT("/audio/sea_first_light.wav", -10.5f),
    BLUEWATER_CRUISE("/audio/bluewater_cruise.wav", -10.5f),
    CORAL_SUNSET("/audio/coral_sunset.wav", -10.0f),
    MOONLIT_DEPTHS("/audio/moonlit_depths.wav", -9.5f),
    DOCKSIDE_MARKET("/audio/dockside_market.wav", -10.5f);

    final String resourcePath;
    final float gainDb;

    MusicTrack(String resourcePath, float gainDb) {
        this.resourcePath = resourcePath;
        this.gainDb = gainDb;
    }

    @Override
    public String resourcePath() {
        return resourcePath;
    }

    @Override
    public float gainDb() {
        return gainDb;
    }
}

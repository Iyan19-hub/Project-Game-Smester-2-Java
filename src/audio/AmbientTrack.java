/** Environmental ambience loops layered below the melancholic soundtrack. */
enum AmbientTrack implements LoopAudioTrack {
    FOREST_RIVER("/audio/ambience/forest_river.wav", -16.5f),
    SEA_DAWN("/audio/ambience/sea_dawn.wav", -16.0f),
    SEA_DAY("/audio/ambience/sea_day.wav", -15.5f),
    SEA_SUNSET("/audio/ambience/sea_sunset.wav", -16.0f),
    SEA_NIGHT("/audio/ambience/sea_night.wav", -15.0f);

    private final String resourcePath;
    private final float gainDb;

    AmbientTrack(String resourcePath, float gainDb) {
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

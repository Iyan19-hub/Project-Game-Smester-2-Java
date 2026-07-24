/** Common contract for looping music and environmental ambience resources. */
interface LoopAudioTrack {
    String resourcePath();
    float gainDb();
}

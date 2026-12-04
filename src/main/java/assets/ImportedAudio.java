package assets;

/**
 * The imported form of an audio clip (Chapter 13 §13.3, Chapter 05):
 * what the importer validated and measured. Decoding to PCM and
 * streaming arrive with the audio system in Phase 4; this record
 * is the import result, not the playable clip.
 */
public record ImportedAudio(
        String id,
        String format,
        int sampleRate,
        int channels,
        double durationSeconds,
        boolean downmixedToMono,
        String sha256) {

    /** True when the clip is mono, either in the source or after the positional downmix. */
    public boolean isMono() {
        return channels == 1 || downmixedToMono;
    }
}

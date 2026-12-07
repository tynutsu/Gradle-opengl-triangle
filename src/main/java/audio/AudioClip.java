package audio;

/**
 * A decoded audio clip (Chapter 05 §5.3): the playable form of
 * an imported asset. Short SFX (≤ 5 s, or ≤ 1 MB decoded) are
 * fully loaded into OpenAL buffers; music is streamed instead
 * and never sits fully in memory (see {@link MusicStreamer}).
 * PCM is 16-bit signed, interleaved, at {@link #sampleRate}.
 */
public final class AudioClip {

    private final String assetId;
    private final String format;
    private final int sampleRate;
    private final int channels;
    /** Decoded PCM, interleaved, 16-bit signed; empty for a streamed clip. */
    private final short[] pcm;
    /** Loop start in seconds (0 by default); the body loops from here. */
    private final float loopStartSeconds;
    /** Loop end in seconds (the clip end by default). */
    private final float loopEndSeconds;
    /** True when this clip is streamed (OGG music) rather than fully loaded. */
    private final boolean streamed;

    public AudioClip(String assetId, String format, int sampleRate, int channels, short[] pcm,
                     float loopStartSeconds, float loopEndSeconds, boolean streamed) {
        if (assetId == null || assetId.isBlank()) {
            throw new IllegalArgumentException("A clip needs a non-blank asset id");
        }
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("A clip needs a sample rate above 0");
        }
        if (channels != 1 && channels != 2) {
            throw new IllegalArgumentException("A clip must be mono or stereo, not " + channels + " channels");
        }
        if (pcm == null) {
            throw new IllegalArgumentException("A clip needs PCM data (empty for a streamed clip)");
        }
        this.assetId = assetId;
        this.format = format;
        this.sampleRate = sampleRate;
        this.channels = channels;
        this.pcm = pcm;
        this.loopStartSeconds = Math.max(0f, loopStartSeconds);
        this.loopEndSeconds = loopEndSeconds > 0 ? loopEndSeconds : durationSeconds();
        this.streamed = streamed;
    }

    public String assetId() {
        return assetId;
    }

    public String format() {
        return format;
    }

    public int sampleRate() {
        return sampleRate;
    }

    public int channels() {
        return channels;
    }

    public boolean isMono() {
        return channels == 1;
    }

    /** The decoded PCM, interleaved; empty for a streamed clip. */
    public short[] pcm() {
        return pcm;
    }

    /** The number of frames (one frame = one sample per channel). */
    public int frames() {
        return channels == 0 ? 0 : pcm.length / channels;
    }

    /**
     * The clip length in seconds. For a fully loaded clip it is
     * the PCM length; for a streamed clip — which holds no PCM —
     * it is the loop span (loop end minus loop start), which the
     * loader sets to the file length. A streamed clip that
     * reported 0 s would look finished before it started.
     */
    public float durationSeconds() {
        if (streamed) {
            return Math.max(0f, loopEndSeconds - loopStartSeconds);
        }
        return sampleRate == 0 ? 0f : (float) frames() / sampleRate;
    }

    public float loopStartSeconds() {
        return loopStartSeconds;
    }

    public float loopEndSeconds() {
        return loopEndSeconds;
    }

    /** The loop start in samples (frames). */
    public int loopStartFrames() {
        return (int) (loopStartSeconds * sampleRate);
    }

    /** The loop end in samples (frames). */
    public int loopEndFrames() {
        int frames = (int) (loopEndSeconds * sampleRate);
        // A streamed clip holds no PCM, so frames() is 0 — the
        // loop end is the computed value, not the PCM length.
        return streamed ? frames : Math.min(frames(), frames);
    }

    public boolean streamed() {
        return streamed;
    }
}

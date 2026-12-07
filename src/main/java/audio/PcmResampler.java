package audio;

/**
 * Sample-rate conversion (Chapter 05 §5.7): all clips are
 * resampled to the device rate on load, with the resample logged
 * at DEBUG by the caller. Linear interpolation is enough for a
 * resample that happens once at load — it is not a real-time
 * effect. Resampling never changes the channel count; the
 * positional downmix to mono is a separate step
 * ({@link AudioClipLoader}).
 */
public final class PcmResampler {

    private PcmResampler() {
    }

    /**
     * Resamples interleaved PCM from one rate to another. A
     * same-rate request returns the input unchanged.
     */
    public static short[] resample(short[] pcm, int channels, int fromRate, int toRate) {
        if (pcm == null) {
            throw new IllegalArgumentException("PCM data must not be null");
        }
        if (channels != 1 && channels != 2) {
            throw new IllegalArgumentException("PCM must be mono or stereo");
        }
        if (fromRate <= 0 || toRate <= 0) {
            throw new IllegalArgumentException("Sample rates must be above 0");
        }
        if (fromRate == toRate) {
            return pcm;
        }
        int inFrames = pcm.length / channels;
        int outFrames = Math.max(1, (int) Math.round((double) inFrames * toRate / fromRate));
        short[] out = new short[outFrames * channels];
        double step = (double) fromRate / toRate;
        for (int frame = 0; frame < outFrames; frame++) {
            double position = frame * step;
            int base = (int) position;
            double fraction = position - base;
            int next = Math.min(base + 1, inFrames - 1);
            for (int channel = 0; channel < channels; channel++) {
                int a = pcm[base * channels + channel];
                int b = pcm[next * channels + channel];
                out[frame * channels + channel] = (short) Math.round(a + (b - a) * fraction);
            }
        }
        return out;
    }

    /**
     * Downmixes interleaved stereo PCM to mono (the average of
     * the two channels). OpenAL positional audio requires mono —
     * a stereo positional source is silently non-positional in
     * raw OpenAL, so the engine downmixes with a WARN instead.
     */
    public static short[] downmixToMono(short[] pcm) {
        if (pcm == null) {
            throw new IllegalArgumentException("PCM data must not be null");
        }
        if (pcm.length % 2 != 0) {
            throw new IllegalArgumentException("Stereo PCM must have an even sample count");
        }
        short[] mono = new short[pcm.length / 2];
        for (int i = 0; i < mono.length; i++) {
            mono[i] = (short) ((pcm[i * 2] + pcm[i * 2 + 1]) / 2);
        }
        return mono;
    }
}

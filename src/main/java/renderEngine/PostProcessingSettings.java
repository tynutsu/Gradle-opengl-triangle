package renderEngine;

/**
 * Runtime switches for the HDR presentation pass. FXAA and MSAA
 * are alternatives; zero samples means single-sampled rendering.
 */
public record PostProcessingSettings(float exposure, boolean bloom, boolean vignette,
                                     boolean fxaa, int msaaSamples) {

    public static final PostProcessingSettings DEFAULT =
            new PostProcessingSettings(1.0f, false, false, true, 0);

    public PostProcessingSettings {
        if (!Float.isFinite(exposure) || exposure <= 0.0f) {
            throw new IllegalArgumentException("Exposure must be finite and greater than zero");
        }
        if (msaaSamples < 0 || msaaSamples == 1) {
            throw new IllegalArgumentException("MSAA samples must be zero or at least two");
        }
        if (fxaa && msaaSamples > 0) {
            throw new IllegalArgumentException("FXAA and MSAA are alternative anti-aliasing modes");
        }
    }
}

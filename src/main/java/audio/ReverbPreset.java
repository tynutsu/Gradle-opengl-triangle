package audio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * EFX reverb presets (Chapter 05 §5.5): one per scene zone,
 * stored in the scene file under
 * {@code "audio": { "reverbPreset": "hall" }}. A scene with no
 * preset gets {@code "none"}. EFX availability is queried at
 * startup; if the driver lacks EFX, reverb is disabled and a
 * WARN is logged once — the game must not fail on a driver
 * without effects.
 */
public enum ReverbPreset {
    /** No reverb. */
    NONE(0f, 0f, 0f, 0f),
    /** A stone hall: long decay, dense, diffuse. */
    HALL(2.8f, 0.9f, 0.85f, 0.7f),
    /** A narrow stone corridor: medium decay, less diffuse. */
    CORRIDOR(1.4f, 0.7f, 0.6f, 0.5f),
    /** Open air: short decay, sparse. */
    OUTDOOR(0.4f, 0.3f, 0.4f, 0.3f);

    private static final Logger LOGGER = LoggerFactory.getLogger(ReverbPreset.class);

    private final float decaySeconds;
    private final float density;
    private final float diffusion;
    private final float gain;

    ReverbPreset(float decaySeconds, float density, float diffusion, float gain) {
        this.decaySeconds = decaySeconds;
        this.density = density;
        this.diffusion = diffusion;
        this.gain = gain;
    }

    /** The reverb decay time in seconds. */
    public float decaySeconds() {
        return decaySeconds;
    }

    /** The reverb density (0.0–1.0). */
    public float density() {
        return density;
    }

    /** The reverb diffusion (0.0–1.0). */
    public float diffusion() {
        return diffusion;
    }

    /** The reverb gain (0.0–1.0). */
    public float gain() {
        return gain;
    }

    /**
     * The preset for a scene-file name, or {@code NONE} with a
     * WARN when the name is unknown — a scene from a later phase
     * must not fail to load over a preset this build does not
     * know yet.
     */
    public static ReverbPreset fromName(String name) {
        if (name == null || name.isBlank()) {
            return NONE;
        }
        for (ReverbPreset preset : values()) {
            if (preset.name().equalsIgnoreCase(name.trim())) {
                return preset;
            }
        }
        LOGGER.warn("Unknown reverb preset '{}'; using 'none'", name);
        return NONE;
    }
}

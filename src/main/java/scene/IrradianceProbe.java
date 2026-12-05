package scene;

import java.util.Arrays;

/**
 * A spatial sample of baked diffuse irradiance. The nine RGB
 * spherical-harmonic coefficients are stored in basis-major order;
 * an absent coefficient array marks a probe that still needs baking.
 */
public final class IrradianceProbe implements Component {

    public static final int SH_COEFFICIENT_COUNT = 9;
    public static final int CHANNEL_COUNT = 3;
    public static final int DATA_SIZE = SH_COEFFICIENT_COUNT * CHANNEL_COUNT;
    public static final int MAX_PROBES = 8;

    private final float influenceRadius;
    private final float[] coefficients;

    public IrradianceProbe(float influenceRadius) {
        this(influenceRadius, null);
    }

    public IrradianceProbe(float influenceRadius, float[] coefficients) {
        if (!Float.isFinite(influenceRadius) || influenceRadius <= 0) {
            throw new IllegalArgumentException("Probe influence radius must be finite and positive");
        }
        if (coefficients != null && coefficients.length != DATA_SIZE) {
            throw new IllegalArgumentException(
                    "Probe coefficients must contain " + DATA_SIZE + " finite values");
        }
        if (coefficients != null) {
            for (float coefficient : coefficients) {
                if (!Float.isFinite(coefficient)) {
                    throw new IllegalArgumentException("Probe coefficients must contain only finite values");
                }
            }
        }
        this.influenceRadius = influenceRadius;
        this.coefficients = coefficients == null ? null : coefficients.clone();
    }

    public float influenceRadius() {
        return influenceRadius;
    }

    public boolean isBaked() {
        return coefficients != null;
    }

    /** Returns the baked coefficients, or null when this probe has not been baked. */
    public float[] coefficients() {
        return coefficients == null ? null : coefficients.clone();
    }

    public IrradianceProbe withCoefficients(float[] bakedCoefficients) {
        return new IrradianceProbe(influenceRadius, bakedCoefficients);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IrradianceProbe probe
                && Float.compare(influenceRadius, probe.influenceRadius) == 0
                && Arrays.equals(coefficients, probe.coefficients);
    }

    @Override
    public int hashCode() {
        return 31 * Float.hashCode(influenceRadius) + Arrays.hashCode(coefficients);
    }
}

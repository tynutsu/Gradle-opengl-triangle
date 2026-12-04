package renderEngine;

/**
 * The sRGB ↔ linear conversions (Chapter 03 §3.7). The engine
 * works in linear space everywhere: lighting is computed on
 * linear values, and only the framebuffer converts back to sRGB
 * on output. An albedo picked in a colour picker is sRGB, so it
 * must be decoded to linear before it reaches the shader —
 * feeding sRGB values straight into the lighting maths makes
 * everything look washed out, because the same conversion then
 * happens twice.
 *
 * <p>The formulas are the standard IEC 61966-2-1 ones: a linear
 * segment below 0.0031308 (0.04045 on the sRGB side), a power
 * curve above it. The shader does the same conversion in
 * {@code pbr.frag} for texture samples; this class is the CPU
 * side, used for material colours and for the round-trip test.</p>
 */
public final class Srgb {

    private Srgb() {
    }

    /** Converts one sRGB channel (0..1) to linear. */
    public static float toLinear(float srgb) {
        if (srgb <= 0.04045f) {
            return srgb / 12.92f;
        }
        return (float) Math.pow((srgb + 0.055f) / 1.055f, 2.4);
    }

    /** Converts one linear channel (0..1) to sRGB. */
    public static float toSrgb(float linear) {
        if (linear <= 0.0031308f) {
            return linear * 12.92f;
        }
        return 1.055f * (float) Math.pow(linear, 1.0 / 2.4) - 0.055f;
    }

    /** Converts an sRGB colour (r, g, b, each 0..1) to linear, component by component. */
    public static float[] toLinear(float r, float g, float b) {
        return new float[]{toLinear(r), toLinear(g), toLinear(b)};
    }

    /** Converts an sRGB colour array {@code [r, g, b]} to linear, component by component. */
    public static float[] toLinear(float[] srgb) {
        return new float[]{toLinear(srgb[0]), toLinear(srgb[1]), toLinear(srgb[2])};
    }

    /** Converts a linear colour (r, g, b, each 0..1) to sRGB, component by component. */
    public static float[] toSrgb(float r, float g, float b) {
        return new float[]{toSrgb(r), toSrgb(g), toSrgb(b)};
    }

    /** Converts a linear colour array {@code [r, g, b]} to sRGB, component by component. */
    public static float[] toSrgb(float[] linear) {
        return new float[]{toSrgb(linear[0]), toSrgb(linear[1]), toSrgb(linear[2])};
    }
}

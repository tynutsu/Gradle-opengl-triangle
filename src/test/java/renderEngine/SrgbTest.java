package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: the sRGB ↔ linear conversions (Chapter 03 §3.7).
 * The reference values are the standard IEC 61966-2-1 curve:
 * sRGB 0.5 is linear 0.2140, sRGB 0.04045 is the kink between
 * the linear segment and the power curve.
 */
@Tag("unit")
class SrgbTest {

    private static final float EPSILON = 1e-4f;

    @Test
    void fixedPoints() {
        assertEquals(0.0f, Srgb.toLinear(0.0f), EPSILON);
        assertEquals(1.0f, Srgb.toLinear(1.0f), EPSILON);
        assertEquals(0.0f, Srgb.toSrgb(0.0f), EPSILON);
        assertEquals(1.0f, Srgb.toSrgb(1.0f), EPSILON);
    }

    @Test
    void midGreyDecodesToLinear() {
        assertEquals(0.2140f, Srgb.toLinear(0.5f), 1e-3f);
        assertEquals(0.5f, Srgb.toSrgb(0.2140f), 1e-3f);
    }

    @Test
    void roundTripIsIdentity() {
        float[] samples = {0.0f, 0.01f, 0.04045f, 0.1f, 0.25f, 0.5f, 0.75f, 0.9f, 1.0f};
        for (float srgb : samples) {
            assertEquals(srgb, Srgb.toSrgb(Srgb.toLinear(srgb)), 1e-4f, "sRGB " + srgb);
            assertEquals(srgb, Srgb.toLinear(Srgb.toSrgb(srgb)), 1e-4f, "linear " + srgb);
        }
    }

    @Test
    void linearSegmentBelowTheKink() {
        // Below 0.04045 the conversion is a straight division by 12.92.
        assertEquals(0.02f / 12.92f, Srgb.toLinear(0.02f), EPSILON);
        assertEquals(0.002f * 12.92f, Srgb.toSrgb(0.002f), EPSILON);
    }
}

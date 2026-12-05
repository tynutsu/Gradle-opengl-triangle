package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the Cook-Torrance BRDF pieces (Chapter 03 §3.4.2).
 * The reference values are hand-computed from the formulas, and
 * are the same numbers the GLSL in pbr.frag must reproduce —
 * if the shader disagrees with these, one of the two is wrong.
 */
@Tag("unit")
class BrdfTest {

    private static final float EPSILON = 1e-4f;

    @Test
    void ggxDistributionAtFullAlignmentAndFullRoughness() {
        // nDotH = 1, roughness = 1: a = 1, a2 = 1, denom = 1, so D = 1/PI.
        assertEquals(1.0f / (float) Math.PI, Brdf.distributionGgx(1.0f, 1.0f), EPSILON);
    }

    @Test
    void ggxDistributionAtGrazingAngle() {
        // nDotH = 0, roughness = 0.5: a = 0.25, a2 = 0.0625, denom = 1, so D = 0.0625/PI.
        assertEquals(0.0625f / (float) Math.PI, Brdf.distributionGgx(0.0f, 0.5f), EPSILON);
    }

    @Test
    void ggxDistributionGrowsAsRoughnessFalls() {
        // At nDotH = 1, D = 1 / (PI * roughness^4): a smoother
        // surface concentrates the reflection into a sharper peak.
        float rough = Brdf.distributionGgx(1.0f, 0.9f);
        float smooth = Brdf.distributionGgx(1.0f, 0.1f);
        assertEquals(1.0f / ((float) Math.PI * 0.6561f), rough, 1e-3f);
        assertEquals(10000.0f / (float) Math.PI, smooth, 5.0f);
        assertTrue(smooth > rough);
    }

    @Test
    void geometryTermAtNormalIncidenceIsOne() {
        assertEquals(1.0f, Brdf.geometrySchlickGgx(1.0f, 0.0f), EPSILON);
        assertEquals(1.0f, Brdf.geometrySchlickGgx(1.0f, 1.0f), EPSILON);
    }

    @Test
    void geometryTermFallsWithAngleAndRoughness() {
        // nDotV = 0.5, roughness 0: k = 1/8, G = 0.5 / (0.5 * 0.875 + 0.125) = 0.8889.
        assertEquals(0.8889f, Brdf.geometrySchlickGgx(0.5f, 0.0f), 1e-3f);
        // nDotV = 0.5, roughness 1: k = 0.5, G = 0.5 / (0.5 * 0.5 + 0.5) = 0.6667.
        assertEquals(0.6667f, Brdf.geometrySchlickGgx(0.5f, 1.0f), 1e-3f);
    }

    @Test
    void smithGeometryIsTheProductOfBothDirections() {
        float expected = Brdf.geometrySchlickGgx(0.8f, 0.5f) * Brdf.geometrySchlickGgx(0.6f, 0.5f);
        assertEquals(expected, Brdf.geometrySmith(0.8f, 0.6f, 0.5f), EPSILON);
    }

    @Test
    void fresnelAtNormalIncidenceIsF0AndAtGrazingIsOne() {
        assertEquals(0.04f, Brdf.fresnelSchlick(1.0f, 0.04f), EPSILON);
        assertEquals(1.0f, Brdf.fresnelSchlick(0.0f, 0.04f), EPSILON);
        assertEquals(0.5f, Brdf.fresnelSchlick(1.0f, 0.5f), EPSILON);
    }
}

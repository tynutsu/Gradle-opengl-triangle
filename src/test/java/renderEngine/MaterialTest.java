package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the Material JSON format — defaults, sRGB
 * decoding, clamping, transparency, and rejection of malformed
 * documents. No GL context; materials are pure data.
 */
@Tag("unit")
class MaterialTest {

    private static final float EPSILON = 1e-4f;

    @Test
    void emptyDocumentTakesTheDefaults() {
        Material material = Material.fromJson("{}");
        assertEquals("unnamed", material.name());
        assertArrayEquals(new float[]{1, 1, 1}, material.albedoLinear(), EPSILON);
        assertEquals(0.0f, material.metallic(), EPSILON);
        assertEquals(0.5f, material.roughness(), EPSILON);
        assertEquals(1.0f, material.alpha(), EPSILON);
        assertEquals(0.0f, material.wetness(), EPSILON);
        assertNull(material.albedoTexture());
        assertFalse(material.isTransparent());
    }

    @Test
    void fullDocumentParsesEveryField() {
        Material material = Material.fromJson("""
                {
                  "format": "material",
                  "formatVersion": 1,
                  "name": "steel",
                  "albedo": [0.56, 0.57, 0.58],
                  "metallic": 0.9,
                  "roughness": 0.35,
                  "alpha": 0.8,
                  "wetness": 0.25,
                  "albedoTexture": "textures/checker.png",
                  "emissive": [1.0, 0.5, 0.0],
                  "emissiveIntensity": 2.0
                }
                """);
        assertEquals("steel", material.name());
        assertEquals(0.9f, material.metallic(), EPSILON);
        assertEquals(0.35f, material.roughness(), EPSILON);
        assertEquals(0.8f, material.alpha(), EPSILON);
        assertEquals(0.25f, material.wetness(), EPSILON);
        assertEquals("textures/checker.png", material.albedoTexture());
        assertEquals(2.0f, material.emissiveIntensity(), EPSILON);
        assertTrue(material.isTransparent());
    }

    @Test
    void albedoIsDecodedFromSrgbToLinear() {
        // sRGB 0.5 decodes to linear 0.2140 (the standard curve).
        Material material = Material.fromJson("""
                {"albedo": [0.5, 0.5, 0.5]}
                """);
        assertArrayEquals(new float[]{0.2140f, 0.2140f, 0.2140f}, material.albedoLinear(), 1e-3f);
        // sRGB 0 and 1 are fixed points of the conversion.
        Material black = Material.fromJson("{\"albedo\": [0, 0, 0]}");
        assertArrayEquals(new float[]{0, 0, 0}, black.albedoLinear(), EPSILON);
        Material white = Material.fromJson("{\"albedo\": [1, 1, 1]}");
        assertArrayEquals(new float[]{1, 1, 1}, white.albedoLinear(), EPSILON);
    }

    @Test
    void outOfRangeValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Material("x", new float[]{1, 1, 1}, 1.5f, 0.5f, 1, 0, null, new float[]{0, 0, 0}, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Material("x", new float[]{1, 1, 1}, 0, -0.1f, 1, 0, null, new float[]{0, 0, 0}, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Material("x", new float[]{1, 1, 1}, 0, 0.5f, 1, 1.5f, null, new float[]{0, 0, 0}, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Material("x", new float[]{1, 1}, 0, 0.5f, 1, 0, null, new float[]{0, 0, 0}, 0));
    }

    @Test
    void malformedDocumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Material.fromJson("not json"));
        assertThrows(IllegalArgumentException.class, () -> Material.fromJson("[1, 2, 3]"));
        assertThrows(IllegalArgumentException.class,
                () -> Material.fromJson("{\"format\": \"scene\", \"formatVersion\": 1}"));
        assertThrows(IllegalArgumentException.class,
                () -> Material.fromJson("{\"format\": \"material\", \"formatVersion\": 2}"));
    }

    @Test
    void whiteAndMagentaBuiltIns() {
        assertArrayEquals(new float[]{1, 1, 1}, Material.WHITE.albedoLinear(), EPSILON);
        assertFalse(Material.WHITE.isTransparent());
        assertArrayEquals(new float[]{1, 0, 1}, Material.MAGENTA.albedoLinear(), EPSILON);
    }

    private void assertArrayEquals(float[] expected, float[] actual, float epsilon) {
        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], epsilon, "Element " + i + " differs");
        }
    }
}

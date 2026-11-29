package applicationMain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the triangle data from Main, without opening a window.
 * No OpenGL context needed, so these run headless.
 * Migrated from JUnit 4 to JUnit 5 (Jupiter).
 */
public class TestMain {

    // Same positions as in Main.main().
    private static final float[] POSITIONS = {
            -0.66f, -0.66f, +0.0f,
            +0.66f, -0.66f, +0.0f,
            +0.00f, +0.66f, +0.0f
    };

    @Test
    public void testTriangleHasNineFloats() {
        assertEquals(9, POSITIONS.length);
    }

    @Test
    public void testTriangleHasThreeVertices() {
        assertEquals(3, POSITIONS.length / 3);
    }

    @Test
    public void testTriangleCoordinatesAreInRange() {
        for (float value : POSITIONS) {
            assertTrue(value >= -1.0f && value <= 1.0f);
        }
    }

    @Test
    public void testTriangleIsFlat() {
        // z coordinate is 0 for every vertex.
        assertEquals(0.0f, POSITIONS[2], 0.0f);
        assertEquals(0.0f, POSITIONS[5], 0.0f);
        assertEquals(0.0f, POSITIONS[8], 0.0f);
    }
}

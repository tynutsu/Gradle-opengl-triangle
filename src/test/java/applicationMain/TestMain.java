package applicationMain;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import renderEngine.PrimitiveMeshes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: tests the triangle data (now the one copy in
 * {@link PrimitiveMeshes}, which Main used to build inline),
 * without opening a window. No OpenGL context needed, so these
 * run headless. Fails if the triangle's vertices change shape or
 * leave NDC range.
 * Migrated from JUnit 4 to JUnit 5 (Jupiter).
 */
@Tag("unit")
public class TestMain {

    @Test
    public void testTriangleHasNineFloats() {
        assertEquals(9, PrimitiveMeshes.trianglePositions().length);
    }

    @Test
    public void testTriangleHasThreeVertices() {
        assertEquals(3, PrimitiveMeshes.trianglePositions().length / 3);
    }

    @Test
    public void testTriangleCoordinatesAreInRange() {
        for (float value : PrimitiveMeshes.trianglePositions()) {
            assertTrue(value >= -1.0f && value <= 1.0f);
        }
    }

    @Test
    public void testTriangleIsFlat() {
        // z coordinate is 0 for every vertex.
        float[] positions = PrimitiveMeshes.trianglePositions();
        assertEquals(0.0f, positions[2], 0.0f);
        assertEquals(0.0f, positions[5], 0.0f);
        assertEquals(0.0f, positions[8], 0.0f);
    }
}

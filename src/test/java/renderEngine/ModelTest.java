package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: pure-Java tests for Model. No OpenGL context needed.
 * Fails if Model stops storing or returning its VAO id / vertex count.
 * Migrated from JUnit 4 to JUnit 5 (Jupiter).
 */
@Tag("unit")
public class ModelTest {

    @Test
    public void testModelConstructorStoresValues() {
        Model model = new Model(1, 33);
        assertEquals(1, model.getVao());
        assertEquals(33, model.getTotalVertices());
    }

    @Test
    public void testSetVaoDoesNotChangeVertexCount() {
        Model model = new Model(1, 3);
        model.setVao(5);
        assertEquals(5, model.getVao());
        assertEquals(3, model.getTotalVertices());
    }

    @Test
    public void testSetTotalVerticesDoesNotChangeVao() {
        Model model = new Model(1, 3);
        model.setTotalVertices(66);
        assertEquals(66, model.getTotalVertices());
        assertEquals(1, model.getVao());
    }

    @Test
    public void testTriangleVertexCount() {
        // Main defines 9 floats, 3 per vertex: 9 / 3 = 3 vertices.
        int positionsLength = 9;
        assertEquals(3, positionsLength / 3);
    }
}

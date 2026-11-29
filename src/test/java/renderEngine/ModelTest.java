package renderEngine;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import static org.junit.Assert.assertEquals;

/**
 * Pure-Java tests for Model. No OpenGL context needed.
 * These should still pass after the LWJGL upgrade, apart from
 * the JUnit 4 -> JUnit 5 import change.
 */
@RunWith(JUnit4.class)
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

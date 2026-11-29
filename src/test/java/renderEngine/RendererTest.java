package renderEngine;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Renderer calls OpenGL directly, so it cannot be tested without
 * a window / GL context. This test locks in the clear colour
 * instead, using reflection, so it still runs headless.
 * Migrated from JUnit 4 to JUnit 5 (Jupiter).
 */
public class RendererTest {

    @Test
    public void testClearColour() throws Exception {
        assertEquals(0.12f, getColour("RED"), 0.001f);
        assertEquals(0.00f, getColour("GREEN"), 0.001f);
        assertEquals(0.97f, getColour("BLUE"), 0.001f);
        assertEquals(1.00f, getColour("ALPHA"), 0.001f);
    }

    private float getColour(String name) throws Exception {
        Field field = Renderer.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getFloat(null);
    }
}

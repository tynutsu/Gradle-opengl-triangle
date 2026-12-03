package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: locks in the clear colour via reflection, so it runs
 * headless. Renderer calls OpenGL directly and cannot be tested
 * without a GL context. Fails if the clear colour changes.
 * Migrated from JUnit 4 to JUnit 5 (Jupiter).
 */
@Tag("unit")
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

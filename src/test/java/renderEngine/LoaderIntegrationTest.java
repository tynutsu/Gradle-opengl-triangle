package renderEngine;

import loader.GpuResourceTracker;
import loader.Loader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Integration layer: Loader + Model together in a real (hidden) GL
 * context from {@link TestGlContext}. Fails if model creation stops
 * producing a VAO, or if cleanup leaves GPU resources registered.
 */
@Tag("integration")
public class LoaderIntegrationTest {

    private static final float[] POSITIONS = {
            -0.66f, -0.66f, +0.0f,
            +0.66f, -0.66f, +0.0f,
            +0.00f, +0.66f, +0.0f
    };

    private static boolean glfwInitialised;

    @BeforeAll
    static void initGlfwOnce() {
        glfwInitialised = TestGlContext.init();
    }

    @AfterAll
    static void terminateGlfwOnce() {
        TestGlContext.terminate();
    }

    @Test
    void createModelProducesVaoAndCleansUpWithoutLeaks() {
        assumeTrue(glfwInitialised,
                "GLFW could not initialise (no display). "
                        + "On headless Linux run the tests with xvfb-run.");
        long window = TestGlContext.createHiddenWindow(256, 256, "LoaderIntegrationTest");
        assumeTrue(window != NULL, "GLFW could not create a hidden window (no display).");
        try {
            // The tracker is JVM-global static state shared by every
            // test class in this fork, so assert on the delta this
            // test causes, not on an absolute count.
            int before = GpuResourceTracker.leakedCount();
            Model model = Loader.createModel(POSITIONS);
            assertTrue(model.getVao() > 0, "Created model should have a VAO id");
            assertEquals(3, model.getTotalVertices(), "Triangle has 3 vertices");
            assertEquals(before + 2, GpuResourceTracker.leakedCount(),
                    "One VAO and one VBO should be registered before cleanup");

            Loader.cleanMemory();
            assertEquals(before, GpuResourceTracker.leakedCount(),
                    "Cleanup should unregister every VAO and VBO this test created");
        } finally {
            TestGlContext.destroyWindow(window);
        }
    }
}

package loader;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: the GPU resource tracker, with no GL context. Fails if
 * registration, unregistration or the leak count misbehave.
 */
@Tag("unit")
public class GpuResourceTrackerTest {

    @BeforeEach
    void reset() {
        GpuResourceTracker.resetForTests();
    }

    // The tracker is JVM-global static state, shared by every test
    // class in the same fork. A test that leaves registrations
    // behind would pollute the next class's counts, so clean up
    // after every test too — not just before.
    @AfterEach
    void cleanUp() {
        GpuResourceTracker.resetForTests();
    }

    @Test
    void registerAndUnregister() {
        GpuResourceTracker.register("VAO", 1);
        assertEquals(1, GpuResourceTracker.leakedCount());
        GpuResourceTracker.unregister("VAO", 1);
        assertEquals(0, GpuResourceTracker.leakedCount());
    }

    @Test
    void sameIdInDifferentNamespacesAreDifferentResources() {
        // VAO 1, VBO 1 and program 1 can all exist at once in GL.
        GpuResourceTracker.register("VAO", 1);
        GpuResourceTracker.register("VBO", 1);
        GpuResourceTracker.register("program", 1);
        assertEquals(3, GpuResourceTracker.leakedCount());
        GpuResourceTracker.unregister("VBO", 1);
        assertEquals(2, GpuResourceTracker.leakedCount());
    }

    @Test
    void unregisteringAnUnknownResourceIsHarmless() {
        GpuResourceTracker.unregister("VAO", 99);
        assertEquals(0, GpuResourceTracker.leakedCount());
    }
}

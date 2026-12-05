package renderEngine;

import org.lwjgl.opengl.GL;

import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDefaultWindowHints;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * The one shared helper for any test that needs a GL context (ADR
 * 0003). Integration and visual tests must obtain their context
 * through here, not by duplicating window-creation code in each
 * test. GLFW is initialised once per test class
 * ({@link #init()} / {@link #terminate()}); each test creates and
 * destroys its own hidden window, because GLFW init/terminate per
 * test is unreliable.
 *
 * <p>Headless machines: these tests need a display. On Linux CI run
 * them under {@code xvfb-run}. If GLFW cannot start, {@link #init()}
 * returns false and the test should skip with an assumption, not
 * fail, so the rest of the suite still runs.</p>
 */
public final class TestGlContext {

    private static boolean initialised;

    private TestGlContext() {
        // Static helper only; never instantiated.
    }

    /** Initialises GLFW once. Returns false when there is no display to open. */
    public static boolean init() {
        if (!initialised) {
            initialised = glfwInit();
        }
        return initialised;
    }

    /** Terminates GLFW once, after the last window is destroyed. */
    public static void terminate() {
        if (initialised) {
            glfwTerminate();
            initialised = false;
        }
    }

    /**
     * Creates a hidden window of the given size and makes its context
     * current on this thread, with the same context hints as
     * {@code DesktopGlBackend}: OpenGL 3.3, core profile, forward
     * compatible. Returns the window handle, or {@code NULL} when the
     * window could not be created.
     */
    public static long createHiddenWindow(int width, int height, String title) {
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        long window = glfwCreateWindow(width, height, title, NULL, NULL);
        if (window == NULL) {
            return NULL;
        }
        glfwMakeContextCurrent(window);
        GL.createCapabilities();
        glViewport(0, 0, width, height);
        return window;
    }

    /** Destroys a window created by {@link #createHiddenWindow}. */
    public static void destroyWindow(long window) {
        if (window != NULL) {
            glfwDestroyWindow(window);
        }
    }
}

package renderEngine;

import core.Config;

import org.lwjgl.opengl.GL;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_RESIZABLE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDefaultWindowHints;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwPollEvents;
import static org.lwjgl.glfw.GLFW.glfwSetWindowShouldClose;
import static org.lwjgl.glfw.GLFW.glfwShowWindow;
import static org.lwjgl.glfw.GLFW.glfwSwapBuffers;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.glfw.GLFW.glfwWindowShouldClose;
import static org.lwjgl.opengl.GL11.GL_RENDERER;
import static org.lwjgl.opengl.GL11.GL_VENDOR;
import static org.lwjgl.opengl.GL11.GL_VERSION;
import static org.lwjgl.opengl.GL11.glGetString;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.system.MemoryUtil.NULL;
import static org.slf4j.LoggerFactory.getLogger;

/**
 * Window handling for LWJGL 3.4.1.
 * Replaces the LWJGL 2 Display API, which does not exist in LWJGL 3.
 * The public API used by Main is unchanged: createDisplay(),
 * isCloseRequested(), updateDisplay(), closeDisplay().
 */
public class RenderManager {
    private static final Logger LOGGER = getLogger(RenderManager.class);
    private static final int MINOR_VERSION = 2;
    private static final int MAJOR_VERSION = 3;

    private static long window;

    /** Creates the window from the shipped/user config (see {@link Config}). */
    public static void createDisplay() {
        createDisplay(Config.loadDefault());
    }

    /** Creates the window with the given settings: size, title and vsync come from the config. */
    public static void createDisplay(Config config) {
        if (!glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, MAJOR_VERSION);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, MINOR_VERSION);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        window = glfwCreateWindow(config.windowWidth(), config.windowHeight(),
                config.windowTitle(), NULL, NULL);
        if (window == NULL) {
            glfwTerminate();
            throw new RuntimeException("Failed to create the GLFW window");
        }

        glfwMakeContextCurrent(window);
        // Vsync instead of the old Display.sync(120) frame cap.
        glfwSwapInterval(config.vsync() ? 1 : 0);
        glfwShowWindow(window);

        // Makes the OpenGL functions available on this thread.
        GL.createCapabilities();

        glViewport(0, 0, config.windowWidth(), config.windowHeight());
        LOGGER.info("Display created: {}x{} \"{}\", vsync {}", config.windowWidth(),
                config.windowHeight(), config.windowTitle(), config.vsync());
        LOGGER.info("OpenGL version: {}, vendor: {}, renderer: {}",
                glGetString(GL_VERSION), glGetString(GL_VENDOR), glGetString(GL_RENDERER));
    }

    public static boolean isCloseRequested() {
        return glfwWindowShouldClose(window);
    }

    /** True once a window exists (i.e. {@link #createDisplay()} has run and not yet closed). */
    public static boolean isDisplayCreated() {
        return window != NULL;
    }

    /** Asks the main loop to exit at the next frame check. A no-op before a window exists. */
    public static void requestClose() {
        if (window != NULL) {
            glfwSetWindowShouldClose(window, true);
        }
    }

    public static void updateDisplay() {
        glfwSwapBuffers(window);
        glfwPollEvents();
    }

    public static void closeDisplay() {
        glfwDestroyWindow(window);
        window = NULL;
        glfwTerminate();
    }
}

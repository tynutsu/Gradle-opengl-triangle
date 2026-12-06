package renderEngine;

import java.nio.ByteBuffer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;

import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import ui.minimal.UiContext;
import ui.minimal.UiDrawList;
import ui.minimal.UiRect;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glReadPixels;

/**
 * Integration layer: the UI renderer draws a ui-minimal draw list
 * in a real (hidden) GL context. Fails if a panel, a button or a
 * text label does not reach the framebuffer in the right colour
 * and place. Text orientation is covered by the editor visual
 * golden test, where a human can see it.
 */
@Tag("integration")
public class UiRendererIntegrationTest {

    private static boolean glfwInitialised;

    @BeforeAll
    static void initGlfwOnce() {
        glfwInitialised = TestGlContext.init();
    }

    @AfterAll
    static void terminateGlfwOnce() {
        TestGlContext.terminate();
    }

    /** Framebuffer pixel at (x, y-from-top) in window pixels. */
    private static int[] pixelAt(ByteBuffer frame, int width, int height, int x, int yFromTop) {
        int yFromBottom = height - 1 - yFromTop;
        int offset = (yFromBottom * width + x) * 4;
        return new int[]{
                frame.get(offset) & 0xFF, frame.get(offset + 1) & 0xFF,
                frame.get(offset + 2) & 0xFF, frame.get(offset + 3) & 0xFF};
    }

    @Test
    void drawListReachesTheFramebuffer() {
        assumeTrue(glfwInitialised, "GLFW could not initialise (no display). "
                + "On headless Linux run the tests with xvfb-run.");
        int width = 320;
        int height = 200;
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = backend.createContext(width, height, "UiRendererTest", false);
        UiRenderer uiRenderer = new UiRenderer(backend);
        ByteBuffer frame = null;
        try {
            context.makeCurrent();
            backend.clear(0, 0, 0, 1);

            UiDrawList drawList = new UiDrawList();
            drawList.addRect(10, 10, 200, 100, UiContext.PANEL_BG);
            drawList.addRect(10, 10, 200, 24, UiContext.PANEL_TITLE_BG);
            drawList.addRect(20, 50, 80, 24, UiContext.BUTTON_BG);
            drawList.addText(20, 120, "Hello", 14, UiContext.TEXT);
            uiRenderer.render(drawList, width, height);
            glFinish();

            frame = BufferUtils.createByteBuffer(width * height * 4);
            glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, frame);
        } finally {
            uiRenderer.clear();
            context.close();
        }

        // Panel background (42, 45, 52), away from the title bar and the button.
        assertArrayEquals(new int[]{42, 45, 52, 255},
                pixelAt(frame, width, height, 150, 80), "panel background");
        // Title bar (30, 32, 38).
        assertArrayEquals(new int[]{30, 32, 38, 255},
                pixelAt(frame, width, height, 150, 20), "panel title bar");
        // Button (58, 63, 74).
        assertArrayEquals(new int[]{58, 63, 74, 255},
                pixelAt(frame, width, height, 50, 60), "button");
        // The clear colour outside the panel.
        assertArrayEquals(new int[]{0, 0, 0, 255},
                pixelAt(frame, width, height, 300, 190), "cleared background");

        // The label: some pixels in its box must be near-white text,
        // on the dark panel background.
        int lightPixels = 0;
        for (int x = 20; x < 70; x++) {
            for (int y = 120; y < 136; y++) {
                int[] pixel = pixelAt(frame, width, height, x, y);
                if (pixel[0] > 180 && pixel[1] > 180 && pixel[2] > 180) {
                    lightPixels++;
                }
            }
        }
        assertTrue(lightPixels > 0, "The label should draw light text pixels");
    }

    @Test
    void emptyDrawListAndDegenerateSizeAreNoOps() {
        assumeTrue(glfwInitialised, "GLFW could not initialise (no display). "
                + "On headless Linux run the tests with xvfb-run.");
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = backend.createContext(64, 64, "UiRendererEmptyTest", false);
        UiRenderer uiRenderer = new UiRenderer(backend);
        try {
            context.makeCurrent();
            uiRenderer.render(new UiDrawList(), 64, 64);
            uiRenderer.render(new UiDrawList(), 0, 0);
            glFinish();
        } finally {
            uiRenderer.clear();
            context.close();
        }
    }
}

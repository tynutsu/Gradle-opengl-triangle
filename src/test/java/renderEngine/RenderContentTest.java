package renderEngine;

import loader.Loader;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDefaultWindowHints;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.glReadPixels;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * A real GL test, in the spirit of Playwright for browsers — but
 * for OpenGL. There is no Playwright for OpenGL, so this test does
 * the equivalent itself: it renders one frame in a hidden window,
 * takes a screenshot of the whole framebuffer with
 * {@code glReadPixels}, saves it as a PNG, and compares it
 * pixel-by-pixel against a stored golden image.
 *
 * <p>It also checks specific points, like Playwright checking an
 * element at a point: the centre of the triangle, a point inside
 * near a vertex, and points outside it.</p>
 *
 * <p>The triangle is painted white by the minimal shader in
 * {@code Renderer} (OpenGL 3.2 core profile has no default shader,
 * so without it nothing would draw at all). The test does not check
 * for a specific triangle colour. It checks the shape: points inside
 * the triangle must NOT be the clear colour, points outside it must
 * still BE the clear colour, and the whole picture must match the
 * golden image.</p>
 *
 * <p>Only one test in this class, on purpose: GLFW can only be
 * initialised and terminated once per process in a reliable way,
 * so one hidden window per test run keeps it simple.</p>
 *
 * <p>Headless machines: this test needs a display. On Linux CI run
 * it under {@code xvfb-run} (see NOTES.md). If GLFW cannot start,
 * the test is skipped with an assumption, not failed, so the rest
 * of the suite still runs.</p>
 *
 * <p>The screenshot uses plain Java {@code ImageIO} on purpose, so
 * no extra dependency is needed. LWJGL's STB
 * ({@code stbi_write_png}) would do the same job, but would need
 * the {@code lwjgl-stb} module added to {@code build.gradle}.</p>
 */
@Tag("gl")
public class RenderContentTest {

    // Same triangle Main draws.
    private static final float[] POSITIONS = {
            -0.66f, -0.66f, +0.0f,
            +0.66f, -0.66f, +0.0f,
            +0.00f, +0.66f, +0.0f
    };

    private static final int SIZE = 256;

    // Renderer.clearScreen() uses RED 0.12, GREEN 0.00, BLUE 0.97,
    // ALPHA 1.00. As 8-bit values: 0.12 * 255 = 31, 0.97 * 255 = 247.
    // A tolerance of 2 covers rounding differences between drivers.
    private static final int[] CLEAR_PIXEL = {31, 0, 247, 255};

    // Golden-image comparison. A channel may differ by this much
    // (driver rounding, anti-aliasing at edges) and still count as
    // the same pixel; a pixel is "different" only if any channel
    // is further off than this.
    private static final int CHANNEL_TOLERANCE = 10;
    // Up to this fraction of pixels may differ (edge pixels, where
    // drivers rasterise slightly differently) before the test fails.
    private static final double MAX_MISMATCH_FRACTION = 0.005;

    private static final String GOLDEN_RESOURCE = "/renderEngine/golden-triangle.png";
    private static final Path GOLDEN_SOURCE_PATH =
            Paths.get("src/test/resources/renderEngine/golden-triangle.png");
    private static final Path ACTUAL_PATH =
            Paths.get("build/test-screenshots/render-content-actual.png");

    @Test
    void triangleMatchesGoldenImageAndExpectedPoints() throws Exception {
        long window = NULL;
        boolean glfwInitialised = false;
        ByteBuffer frame = null;

        try {
            // Skip, don't fail, if there is no display to open.
            glfwInitialised = glfwInit();
            assumeTrue(glfwInitialised,
                    "GLFW could not initialise (no display). "
                            + "On headless Linux run the tests with xvfb-run.");

            // Same context hints as the upgraded RenderManager:
            // OpenGL 3.2, core profile, forward compatible.
            glfwDefaultWindowHints();
            glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 2);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

            window = glfwCreateWindow(SIZE, SIZE, "RenderContentTest", NULL, NULL);
            assumeTrue(window != NULL,
                    "GLFW could not create a window (no display). "
                            + "On headless Linux run the tests with xvfb-run.");
            glfwMakeContextCurrent(window);
            GL.createCapabilities();
            glViewport(0, 0, SIZE, SIZE);

            Model model = Loader.createModel(POSITIONS);

            Renderer.clearScreen();
            Renderer.draw(model);
            glFinish();

            // Capture the whole framebuffer, not just a few pixels.
            // glReadPixels counts from the bottom-left corner.
            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            frame = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
            glReadPixels(0, 0, SIZE, SIZE, GL_RGBA, GL_UNSIGNED_BYTE, frame);
        } finally {
            // Clean up while the context is still current, then
            // destroy the window and shut GLFW down.
            try {
                if (window != NULL) {
                    Loader.cleanMemory();
                    Renderer.cleanUp();
                }
            } finally {
                if (window != NULL) {
                    glfwDestroyWindow(window);
                }
                if (glfwInitialised) {
                    glfwTerminate();
                }
            }
        }

        // Assertions and the golden comparison run after cleanup,
        // on the framebuffer already captured above.
        assertTrue(frame != null, "Framebuffer should have been captured before cleanup");

        // --- Explicit point checks, like Playwright at a point ---
        // Pixel (x, y) maps to NDC ((x + 0.5) / 128 - 1, (y + 0.5) / 128 - 1).
        assertInside(frame, 128, 128, "centre of the triangle, NDC (0, 0)");
        assertInside(frame, 128, 192, "near the top vertex, NDC (0, 0.5)");
        assertInside(frame, 64, 64, "near the base-left vertex, NDC (-0.5, -0.5)");
        assertOutside(frame, 5, 5, "bottom-left corner, outside the triangle");
        assertOutside(frame, 250, 250, "top-right corner, outside the triangle");
        assertOutside(frame, 128, 250, "above the top vertex, NDC (0, 0.95)");

        // --- Screenshot / golden-image check ---
        BufferedImage actual = frameToImage(frame);
        Files.createDirectories(ACTUAL_PATH.getParent());
        ImageIO.write(actual, "png", ACTUAL_PATH.toFile());

        if (Boolean.getBoolean("updateGolden")) {
            Files.createDirectories(GOLDEN_SOURCE_PATH.getParent());
            ImageIO.write(actual, "png", GOLDEN_SOURCE_PATH.toFile());
            return; // golden regenerated; nothing to compare against yet
        }

        BufferedImage golden = readGoldenImage();
        compareToGolden(actual, golden);
    }

    private static void assertInside(ByteBuffer frame, int x, int y, String where) {
        assertFalse(isClearColour(pixelAt(frame, x, y)),
                "Pixel at (" + x + ", " + y + ") (" + where + ") should not be "
                        + "the clear colour - it is inside the triangle");
    }

    private static void assertOutside(ByteBuffer frame, int x, int y, String where) {
        assertTrue(isClearColour(pixelAt(frame, x, y)),
                "Pixel at (" + x + ", " + y + ") (" + where + ") should still be "
                        + "the clear colour - it is outside the triangle");
    }

    /** One pixel from the captured framebuffer, as {r, g, b, a}, 0-255. */
    private static int[] pixelAt(ByteBuffer frame, int x, int y) {
        int i = (y * SIZE + x) * 4;
        return new int[]{
                frame.get(i) & 0xFF,
                frame.get(i + 1) & 0xFF,
                frame.get(i + 2) & 0xFF,
                frame.get(i + 3) & 0xFF
        };
    }

    /** Converts the bottom-origin GL framebuffer to a top-origin image. */
    private static BufferedImage frameToImage(ByteBuffer frame) {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int imageY = 0; imageY < SIZE; imageY++) {
            int glY = SIZE - 1 - imageY;
            for (int x = 0; x < SIZE; x++) {
                int[] p = pixelAt(frame, x, glY);
                int argb = (p[3] << 24) | (p[0] << 16) | (p[1] << 8) | p[2];
                image.setRGB(x, imageY, argb);
            }
        }
        return image;
    }

    /** Loads the stored golden image, or skips the test until it exists. */
    private static BufferedImage readGoldenImage() throws Exception {
        try (InputStream in = RenderContentTest.class.getResourceAsStream(GOLDEN_RESOURCE)) {
            // Skip, don't fail, until the golden image is added.
            // TODO: remove this skip once golden-triangle.png is committed.
            assumeTrue(in != null, "Golden image not found on the test classpath: " + GOLDEN_RESOURCE
                        + ". The rendered frame was saved to " + ACTUAL_PATH
                        + " - check it looks right, then run once with "
                        + "-DupdateGolden=true to store it as the golden image, "
                        + "or copy the actual PNG to " + GOLDEN_SOURCE_PATH);
            BufferedImage golden = ImageIO.read(in);
            assertTrue(golden != null, "Golden image could not be read: " + GOLDEN_RESOURCE);
            return golden;
        }
    }

    /** Pixel-by-pixel compare with a small tolerance for drivers. */
    private static void compareToGolden(BufferedImage actual, BufferedImage golden) {
        assertTrue(golden.getWidth() == SIZE && golden.getHeight() == SIZE,
                "Golden image must be " + SIZE + "x" + SIZE + " but is "
                        + golden.getWidth() + "x" + golden.getHeight());

        int mismatched = 0;
        int maxDiff = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int a = actual.getRGB(x, y);
                int g = golden.getRGB(x, y);
                int diff = Math.max(
                        Math.max(Math.abs(((a >> 16) & 0xFF) - ((g >> 16) & 0xFF)),
                                Math.abs(((a >> 8) & 0xFF) - ((g >> 8) & 0xFF))),
                        Math.max(Math.abs((a & 0xFF) - (g & 0xFF)),
                                Math.abs(((a >> 24) & 0xFF) - ((g >> 24) & 0xFF))));
                maxDiff = Math.max(maxDiff, diff);
                if (diff > CHANNEL_TOLERANCE) {
                    mismatched++;
                }
            }
        }

        double fraction = (double) mismatched / (SIZE * SIZE);
        assertTrue(fraction <= MAX_MISMATCH_FRACTION,
                "Rendered frame differs from the golden image: "
                        + mismatched + " of " + (SIZE * SIZE) + " pixels differ "
                        + "by more than " + CHANNEL_TOLERANCE + " per channel "
                        + "(" + String.format("%.2f", fraction * 100) + "%, "
                        + "allowed " + (MAX_MISMATCH_FRACTION * 100) + "%), "
                        + "largest channel difference " + maxDiff + ". "
                        + "See the actual screenshot at " + ACTUAL_PATH
                        + ". If the new picture is correct, regenerate the "
                        + "golden image with -DupdateGolden=true.");
    }

    /** True when a pixel matches the clear colour, within tolerance. */
    private static boolean isClearColour(int[] pixel) {
        return Math.abs(pixel[0] - CLEAR_PIXEL[0]) <= 2
                && Math.abs(pixel[1] - CLEAR_PIXEL[1]) <= 2
                && Math.abs(pixel[2] - CLEAR_PIXEL[2]) <= 2
                && pixel[3] >= 250;
    }
}

package renderEngine;

import loader.Loader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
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
 * <p>Aspect ratios: the test is parameterized over three fixed
 * window sizes — 16:9 (512x288), 4:3 (512x384) and square 1:1
 * (256x256). The window size is fixed by the test, never taken
 * from the machine it runs on, so the same run means the same
 * thing on a 16:9 laptop, a 4:3 display or a square window.
 * The triangle itself is defined in NDC (normalised device
 * coordinates), so its shape in NDC is identical at every aspect
 * ratio; only the pixel coordinates change. Point checks are
 * therefore written in NDC and converted to pixels per case
 * (see {@link #pixelX(double, int)} / {@link #pixelY(double, int)}),
 * never hardcoded as pixels. Each size has its own golden image,
 * compared only against a frame of that same size.</p>
 *
 * <p>GLFW is initialised once for the whole class
 * ({@code @BeforeAll}) and terminated once
 * ({@code @AfterAll}); each parameterized case creates and
 * destroys its own hidden window. GLFW init/terminate per case
 * is unreliable, so it is deliberately not done per case.</p>
 *
 * <p>Headless machines: this test needs a display. On Linux CI run
 * it under {@code xvfb-run} (see NOTES.md). If GLFW cannot start,
 * the test is skipped with an assumption, not failed, so the rest
 * of the suite still runs. Likewise, if the golden image for a
 * given size is not committed yet, that case is skipped, not
 * failed — the point checks for that case have already run by
 * then, so the shape is still verified.</p>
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

    private static boolean glfwInitialised;

    @BeforeAll
    static void initGlfwOnce() {
        // Record, don't assume here: each case assumes this itself,
        // so a missing display skips the cases instead of failing
        // the whole class setup.
        glfwInitialised = glfwInit();
    }

    @AfterAll
    static void terminateGlfwOnce() {
        if (glfwInitialised) {
            glfwTerminate();
        }
    }

    /**
     * Fixed window sizes, one case per aspect ratio.
     * Arguments: label, width, height, golden-file suffix.
     */
    static Stream<Arguments> aspectRatios() {
        return Stream.of(
                Arguments.of("16:9", 512, 288, "16x9"),
                Arguments.of("4:3", 512, 384, "4x3"),
                Arguments.of("1:1", 256, 256, "1x1")
        );
    }

    @ParameterizedTest(name = "{0} {1}x{2}")
    @MethodSource("aspectRatios")
    void triangleMatchesGoldenImageAndExpectedPoints(String label, int width, int height,
                                                     String suffix) throws Exception {
        // Skip, don't fail, if there is no display to open.
        assumeTrue(glfwInitialised,
                "GLFW could not initialise (no display). "
                        + "On headless Linux run the tests with xvfb-run.");

        String goldenResource = "/renderEngine/golden-triangle-" + suffix + ".png";
        Path goldenSourcePath =
                Paths.get("src/test/resources/renderEngine/golden-triangle-" + suffix + ".png");
        Path actualPath =
                Paths.get("build/test-screenshots/render-content-actual-" + suffix + ".png");

        long window = NULL;
        ByteBuffer frame = null;

        try {
            // Same context hints as the upgraded RenderManager:
            // OpenGL 3.2, core profile, forward compatible.
            glfwDefaultWindowHints();
            glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 2);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

            window = glfwCreateWindow(width, height, "RenderContentTest " + label, NULL, NULL);
            assumeTrue(window != NULL,
                    "GLFW could not create a " + width + "x" + height + " window (no display). "
                            + "On headless Linux run the tests with xvfb-run.");
            glfwMakeContextCurrent(window);
            GL.createCapabilities();
            glViewport(0, 0, width, height);

            Model model = Loader.createModel(POSITIONS);

            Renderer.clearScreen();
            Renderer.draw(model);
            glFinish();

            // Capture the whole framebuffer, not just a few pixels.
            // glReadPixels counts from the bottom-left corner.
            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            frame = BufferUtils.createByteBuffer(width * height * 4);
            glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, frame);
        } finally {
            // Clean up while the context is still current, then
            // destroy the window. GLFW itself is terminated once,
            // in @AfterAll, not here.
            try {
                if (window != NULL) {
                    Loader.cleanMemory();
                    Renderer.cleanUp();
                }
            } finally {
                if (window != NULL) {
                    glfwDestroyWindow(window);
                }
            }
        }

        // Assertions and the golden comparison run after cleanup,
        // on the framebuffer already captured above.
        assertTrue(frame != null, "Framebuffer should have been captured before cleanup");

        // --- Explicit point checks, like Playwright at a point ---
        // All points are written in NDC and converted to pixels for
        // this case's width/height, so the same logical points are
        // checked at every aspect ratio. NDC (-1, -1) is the
        // bottom-left corner, (1, 1) the top-right, (0, 0) the centre.
        assertInside(frame, width, height, 0.0, 0.0, "centre of the triangle, NDC (0, 0)");
        assertInside(frame, width, height, 0.0, 0.5, "near the top vertex, NDC (0, 0.5)");
        assertInside(frame, width, height, -0.5, -0.5, "near the base-left vertex, NDC (-0.5, -0.5)");
        assertOutside(frame, width, height, -0.95, -0.95, "bottom-left corner, outside the triangle");
        assertOutside(frame, width, height, 0.95, 0.95, "top-right corner, outside the triangle");
        assertOutside(frame, width, height, 0.0, 0.95, "above the top vertex, NDC (0, 0.95)");

        // --- Screenshot / golden-image check, per size ---
        BufferedImage actual = frameToImage(frame, width, height);
        Files.createDirectories(actualPath.getParent());
        ImageIO.write(actual, "png", actualPath.toFile());

        if (Boolean.getBoolean("updateGolden")) {
            Files.createDirectories(goldenSourcePath.getParent());
            ImageIO.write(actual, "png", goldenSourcePath.toFile());
            return; // golden regenerated; nothing to compare against yet
        }

        BufferedImage golden = readGoldenImage(goldenResource, goldenSourcePath, actualPath);
        compareToGolden(actual, golden, width, height);
    }

    /**
     * NDC x (-1 left, +1 right) to a pixel column. The centre of
     * pixel x covers NDC ((x + 0.5) / width * 2 - 1), so the inverse
     * is x = (ndcX + 1) / 2 * width - 0.5, rounded to the nearest pixel.
     */
    private static int pixelX(double ndcX, int width) {
        return (int) Math.round((ndcX + 1.0) / 2.0 * width - 0.5);
    }

    /**
     * NDC y (-1 bottom, +1 top) to a pixel row, counting from the
     * bottom as glReadPixels does. Same formula as {@link #pixelX},
     * with the height instead of the width.
     */
    private static int pixelY(double ndcY, int height) {
        return (int) Math.round((ndcY + 1.0) / 2.0 * height - 0.5);
    }

    private static void assertInside(ByteBuffer frame, int width, int height,
                                     double ndcX, double ndcY, String where) {
        int x = pixelX(ndcX, width);
        int y = pixelY(ndcY, height);
        assertFalse(isClearColour(pixelAt(frame, width, x, y)),
                "Pixel at (" + x + ", " + y + ") (" + where + ") should not be "
                        + "the clear colour - it is inside the triangle");
    }

    private static void assertOutside(ByteBuffer frame, int width, int height,
                                      double ndcX, double ndcY, String where) {
        int x = pixelX(ndcX, width);
        int y = pixelY(ndcY, height);
        assertTrue(isClearColour(pixelAt(frame, width, x, y)),
                "Pixel at (" + x + ", " + y + ") (" + where + ") should still be "
                        + "the clear colour - it is outside the triangle");
    }

    /** One pixel from the captured framebuffer, as {r, g, b, a}, 0-255. */
    private static int[] pixelAt(ByteBuffer frame, int width, int x, int y) {
        int i = (y * width + x) * 4;
        return new int[]{
                frame.get(i) & 0xFF,
                frame.get(i + 1) & 0xFF,
                frame.get(i + 2) & 0xFF,
                frame.get(i + 3) & 0xFF
        };
    }

    /** Converts the bottom-origin GL framebuffer to a top-origin image. */
    private static BufferedImage frameToImage(ByteBuffer frame, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int imageY = 0; imageY < height; imageY++) {
            int glY = height - 1 - imageY;
            for (int x = 0; x < width; x++) {
                int[] p = pixelAt(frame, width, x, glY);
                int argb = (p[3] << 24) | (p[0] << 16) | (p[1] << 8) | p[2];
                image.setRGB(x, imageY, argb);
            }
        }
        return image;
    }

    /** Loads the stored golden image for this size, or skips the case until it exists. */
    private static BufferedImage readGoldenImage(String goldenResource, Path goldenSourcePath,
                                                 Path actualPath) throws Exception {
        try (InputStream in = RenderContentTest.class.getResourceAsStream(goldenResource)) {
            // Skip, don't fail, until the golden image for this size is added.
            // TODO: remove this skip once the golden images are committed.
            assumeTrue(in != null, "Golden image not found on the test classpath: " + goldenResource
                        + ". The rendered frame was saved to " + actualPath
                        + " - check it looks right, then run once with "
                        + "-DupdateGolden=true to store it as the golden image, "
                        + "or copy the actual PNG to " + goldenSourcePath);
            BufferedImage golden = ImageIO.read(in);
            assertTrue(golden != null, "Golden image could not be read: " + goldenResource);
            return golden;
        }
    }

    /** Pixel-by-pixel compare with a small tolerance for drivers. */
    private static void compareToGolden(BufferedImage actual, BufferedImage golden,
                                        int width, int height) {
        assertTrue(golden.getWidth() == width && golden.getHeight() == height,
                "Golden image must be " + width + "x" + height + " but is "
                        + golden.getWidth() + "x" + golden.getHeight());

        int mismatched = 0;
        int maxDiff = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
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

        double fraction = (double) mismatched / (width * height);
        assertTrue(fraction <= MAX_MISMATCH_FRACTION,
                "Rendered frame differs from the golden image: "
                        + mismatched + " of " + (width * height) + " pixels differ "
                        + "by more than " + CHANNEL_TOLERANCE + " per channel "
                        + "(" + String.format("%.2f", fraction * 100) + "%, "
                        + "allowed " + (MAX_MISMATCH_FRACTION * 100) + "%), "
                        + "largest channel difference " + maxDiff + ". "
                        + "See the actual screenshot in build/test-screenshots"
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

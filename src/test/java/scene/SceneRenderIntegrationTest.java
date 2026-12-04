package scene;

import loader.Loader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import renderEngine.Model;
import renderEngine.PrimitiveMeshes;
import renderEngine.Renderer;
import renderEngine.TestGlContext;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.glReadPixels;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Integration layer: a real scene file, the real scheduler and the
 * real renderer together, in a headless GL context via
 * {@link TestGlContext}. Loads
 * {@code assets/scenes/three-triangles.scene.json}, runs the
 * scheduler for 10 frames, renders each frame and compares the
 * result with the golden image. Fails if the scene does not load,
 * the scheduler throws, or the rendered picture changes.
 *
 * <p>The render loop here mirrors {@code Main.renderScene} — the
 * test drives the same production classes (serializer, scheduler,
 * {@link PrimitiveMeshes}, {@link Renderer}) the app does, it just
 * owns the window itself so the framebuffer can be captured.</p>
 *
 * <p>Regenerate the golden deliberately, never as a side effect of
 * a failing test: run once with {@code -DupdateGolden=true}, check
 * the picture, then commit it.</p>
 */
@Tag("integration")
public class SceneRenderIntegrationTest {

    private static final int WIDTH = 512;
    private static final int HEIGHT = 288;

    // Same clear colour and tolerances as RenderContentTest.
    private static final int[] CLEAR_PIXEL = {31, 0, 247, 255};
    private static final int CHANNEL_TOLERANCE = 10;
    private static final double MAX_MISMATCH_FRACTION = 0.005;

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
    void threeTrianglesSceneLoadsUpdatesAndRendersLikeTheGolden() throws Exception {
        assumeTrue(glfwInitialised,
                "GLFW could not initialise (no display). "
                        + "On headless Linux run the tests with xvfb-run.");

        Scene scene = new SceneSerializer().load(Paths.get("assets", "scenes", "three-triangles.scene.json"));
        assertEquals(3, scene.entityCount());
        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new TransformSystem(), 0);

        long window = NULL;
        ByteBuffer frame = null;
        try {
            window = TestGlContext.createHiddenWindow(WIDTH, HEIGHT, "SceneRenderIntegrationTest");
            assumeTrue(window != NULL,
                    "GLFW could not create a window (no display). "
                            + "On headless Linux run the tests with xvfb-run.");
            for (int frameIndex = 0; frameIndex < 10; frameIndex++) {
                scheduler.update(scene, 1.0f / 60.0f);
                Renderer.clearScreen();
                renderScene(scene);
            }
            glFinish();
            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            frame = BufferUtils.createByteBuffer(WIDTH * HEIGHT * 4);
            glReadPixels(0, 0, WIDTH, HEIGHT, GL_RGBA, GL_UNSIGNED_BYTE, frame);
        } finally {
            try {
                if (window != NULL) {
                    Loader.cleanMemory();
                    PrimitiveMeshes.clear();
                    Renderer.cleanUp();
                }
            } finally {
                TestGlContext.destroyWindow(window);
            }
        }

        assertTrue(frame != null, "Framebuffer should have been captured before cleanup");

        // One point inside each triangle, plus points outside all three.
        assertInside(frame, -0.6, 0.0, "centre of the left triangle");
        assertInside(frame, -0.6, -0.5, "lower half of the left triangle");
        assertInside(frame, 0.0, 0.0, "centre of the middle triangle");
        assertInside(frame, 0.0, 0.2, "upper half of the middle triangle");
        assertInside(frame, 0.6, 0.0, "centre of the right triangle");
        assertInside(frame, 0.9, -0.9, "lower half of the right triangle");
        assertOutside(frame, 0.95, 0.95, "top-right corner, outside every triangle");
        assertOutside(frame, -0.95, 0.95, "top-left corner, outside every triangle");
        assertOutside(frame, 0.0, 0.95, "above the middle triangle, outside the right one");
        assertOutside(frame, -0.95, -0.95, "bottom-left corner, outside every triangle");

        BufferedImage actual = frameToImage(frame, WIDTH, HEIGHT);
        Path actualPath = Paths.get("build/test-screenshots/scene-three-triangles-actual-16x9.png");
        Files.createDirectories(actualPath.getParent());
        ImageIO.write(actual, "png", actualPath.toFile());

        Path goldenSourcePath =
                Paths.get("src/test/resources/renderEngine/golden-three-triangles-16x9.png");
        if (Boolean.getBoolean("updateGolden")) {
            Files.createDirectories(goldenSourcePath.getParent());
            ImageIO.write(actual, "png", goldenSourcePath.toFile());
            return;
        }
        BufferedImage golden;
        try (InputStream in = getClass().getResourceAsStream("/renderEngine/golden-three-triangles-16x9.png")) {
            assertTrue(in != null, "Golden image not found on the test classpath: "
                    + "/renderEngine/golden-three-triangles-16x9.png. The rendered frame was saved to "
                    + actualPath + " - check it looks right, then run once with "
                    + "-DupdateGolden=true to store it as the golden image");
            golden = ImageIO.read(in);
        }
        assertTrue(golden != null, "Golden image could not be read");
        compareToGolden(actual, golden);
    }

    /** The same draw loop Main runs, over the loaded scene. */
    private static void renderScene(Scene scene) {
        for (Entity entity : scene.entitiesWith(Transform.class, MeshRenderer.class)) {
            MeshRenderer meshRenderer = scene.getComponent(entity, MeshRenderer.class);
            if (!meshRenderer.visible()) {
                continue;
            }
            Model model = PrimitiveMeshes.modelFor(meshRenderer.meshAssetId());
            if (model == null) {
                continue;
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            Renderer.draw(model, transform.worldMatrix().toArray());
        }
    }

    private static int pixelX(double ndcX) {
        return (int) Math.round((ndcX + 1.0) / 2.0 * WIDTH - 0.5);
    }

    private static int pixelY(double ndcY) {
        return (int) Math.round((ndcY + 1.0) / 2.0 * HEIGHT - 0.5);
    }

    private static int[] pixelAt(ByteBuffer frame, int x, int y) {
        int i = (y * WIDTH + x) * 4;
        return new int[]{
                frame.get(i) & 0xFF,
                frame.get(i + 1) & 0xFF,
                frame.get(i + 2) & 0xFF,
                frame.get(i + 3) & 0xFF
        };
    }

    private static boolean isClearColour(int[] pixel) {
        return Math.abs(pixel[0] - CLEAR_PIXEL[0]) <= 2
                && Math.abs(pixel[1] - CLEAR_PIXEL[1]) <= 2
                && Math.abs(pixel[2] - CLEAR_PIXEL[2]) <= 2
                && pixel[3] >= 250;
    }

    private static void assertInside(ByteBuffer frame, double ndcX, double ndcY, String where) {
        assertFalse(isClearColour(pixelAt(frame, pixelX(ndcX), pixelY(ndcY))),
                "Pixel at NDC (" + ndcX + ", " + ndcY + ") (" + where + ") should not be the clear colour");
    }

    private static void assertOutside(ByteBuffer frame, double ndcX, double ndcY, String where) {
        assertTrue(isClearColour(pixelAt(frame, pixelX(ndcX), pixelY(ndcY))),
                "Pixel at NDC (" + ndcX + ", " + ndcY + ") (" + where + ") should still be the clear colour");
    }

    private static BufferedImage frameToImage(ByteBuffer frame, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int imageY = 0; imageY < height; imageY++) {
            int glY = height - 1 - imageY;
            for (int x = 0; x < width; x++) {
                int[] p = pixelAt(frame, x, glY);
                image.setRGB(x, imageY, (p[3] << 24) | (p[0] << 16) | (p[1] << 8) | p[2]);
            }
        }
        return image;
    }

    private static void compareToGolden(BufferedImage actual, BufferedImage golden) {
        assertTrue(golden.getWidth() == WIDTH && golden.getHeight() == HEIGHT,
                "Golden image must be " + WIDTH + "x" + HEIGHT + " but is "
                        + golden.getWidth() + "x" + golden.getHeight());
        int mismatched = 0;
        int maxDiff = 0;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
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
        double fraction = (double) mismatched / (WIDTH * HEIGHT);
        assertTrue(fraction <= MAX_MISMATCH_FRACTION,
                "Rendered frame differs from the golden image: "
                        + mismatched + " of " + (WIDTH * HEIGHT) + " pixels differ "
                        + "by more than " + CHANNEL_TOLERANCE + " per channel ("
                        + String.format("%.2f", fraction * 100) + "%, allowed "
                        + (MAX_MISMATCH_FRACTION * 100) + "%), largest channel difference "
                        + maxDiff + ". See the actual screenshot in build/test-screenshots"
                        + ". If the new picture is correct, regenerate the golden image "
                        + "with -DupdateGolden=true.");
    }
}

package renderEngine;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import core.render.DesktopGlBackend;
import core.render.RenderBackend.Context;
import scene.Camera;
import scene.Entity;
import scene.Scene;
import scene.TextRenderer;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.glReadPixels;

@Tag("visual")
class SdfTextVisualTest {

    private static final int WIDTH = 512;
    private static final int HEIGHT = 288;
    private static final int CHANNEL_TOLERANCE = 10;
    private static final double MAX_MISMATCH_FRACTION = 0.005;
    private static final String SAMPLE_TEXT = "Școala înțeleaptă";

    @Test
    void romanianTextMatchesGoldenImage() throws Exception {
        Path goldenPath = Path.of("src", "test", "resources", "renderEngine", "golden-sdf-romanian.png");
        Path actualPath = Path.of("build", "test-screenshots", "sdf-text-romanian-actual.png");
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context;
        try {
            context = backend.createContext(WIDTH, HEIGHT, "SdfTextVisualTest", false);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }

        PbrRenderer renderer = null;
        try {
            Scene scene = new Scene("Romanian SDF Golden");
            Entity cameraEntity = scene.createEntity("Camera");
            scene.addComponent(cameraEntity, new Transform(new Vec3(0, 0, 3), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(cameraEntity, new Camera());
            Entity textEntity = scene.createEntity("Text");
            scene.addComponent(textEntity, new Transform(new Vec3(-2.05f, -0.1f, 0), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(textEntity, new TextRenderer(
                    SAMPLE_TEXT, 0.55f, new Vec3(0, 1, 0), false, true, 0));
            new TransformSystem().update(scene, 0);

            renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);
            renderer.render(scene, context);
            glFinish();

            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            ByteBuffer frame = ByteBuffer.allocateDirect(WIDTH * HEIGHT * 4);
            glReadPixels(0, 0, WIDTH, HEIGHT, GL_RGBA, GL_UNSIGNED_BYTE, frame);
            BufferedImage actual = frameToImage(frame);
            int greenPixels = countGreenPixels(frame);
            assertTrue(greenPixels > 100, "Romanian SDF text should render visible glyphs; found "
                    + greenPixels + " green pixels");

            Files.createDirectories(actualPath.getParent());
            assertTrue(ImageIO.write(actual, "png", actualPath.toFile()));
            if (Boolean.getBoolean("updateGolden")) {
                Files.createDirectories(goldenPath.getParent());
                assertTrue(ImageIO.write(actual, "png", goldenPath.toFile()));
                return;
            }

            assertTrue(Files.isRegularFile(goldenPath),
                    "Golden image missing: " + goldenPath + " — run testVisual -DupdateGolden=true");
            compareToGolden(actual, ImageIO.read(goldenPath.toFile()));
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }

    private static int countGreenPixels(ByteBuffer frame) {
        int count = 0;
        for (int pixel = 0; pixel < WIDTH * HEIGHT; pixel++) {
            int offset = pixel * 4;
            int red = frame.get(offset) & 0xFF;
            int green = frame.get(offset + 1) & 0xFF;
            int blue = frame.get(offset + 2) & 0xFF;
            if (green > red + 30 && green > blue + 30) {
                count++;
            }
        }
        return count;
    }

    private static BufferedImage frameToImage(ByteBuffer frame) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int sourceY = HEIGHT - 1 - y;
                int offset = (sourceY * WIDTH + x) * 4;
                int red = frame.get(offset) & 0xFF;
                int green = frame.get(offset + 1) & 0xFF;
                int blue = frame.get(offset + 2) & 0xFF;
                image.setRGB(x, y, (red << 16) | (green << 8) | blue);
            }
        }
        return image;
    }

    private static void compareToGolden(BufferedImage actual, BufferedImage golden) {
        assertTrue(actual.getWidth() == golden.getWidth() && actual.getHeight() == golden.getHeight(),
                "Golden image dimensions do not match the rendered frame");
        int mismatches = 0;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int a = actual.getRGB(x, y);
                int g = golden.getRGB(x, y);
                int redDelta = Math.abs(((a >> 16) & 0xFF) - ((g >> 16) & 0xFF));
                int greenDelta = Math.abs(((a >> 8) & 0xFF) - ((g >> 8) & 0xFF));
                int blueDelta = Math.abs((a & 0xFF) - (g & 0xFF));
                if (redDelta > CHANNEL_TOLERANCE || greenDelta > CHANNEL_TOLERANCE
                        || blueDelta > CHANNEL_TOLERANCE) {
                    mismatches++;
                }
            }
        }
        double mismatchFraction = (double) mismatches / (WIDTH * HEIGHT);
        assertTrue(mismatchFraction <= MAX_MISMATCH_FRACTION,
                "Golden mismatch: " + mismatches + " of " + (WIDTH * HEIGHT)
                        + " pixels differ (" + mismatchFraction + ")");
    }
}

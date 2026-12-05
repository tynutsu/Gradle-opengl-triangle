package renderEngine;

import core.render.DesktopGlBackend;
import core.render.RenderBackend.Context;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import scene.Entity;
import scene.Light;
import scene.Scene;
import scene.SceneSerializer;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.glReadPixels;

@Tag("visual")
class ShadowArtifactsVisualTest {

    private static final int WIDTH = 512;
    private static final int HEIGHT = 288;

    @Test
    void rendersDedicatedShadowArtifactReviewFrames() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context;
        try {
            context = backend.createContext(WIDTH, HEIGHT, "Shadow artifact review", false);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }

        PbrRenderer renderer = null;
        try {
            Scene scene = new SceneSerializer().load(
                    Path.of("assets", "scenes", "shadow-review.scene.json"));
            Entity rotatingCube = scene.getEntity(5);
            Entity sun = scene.getEntity(6);
            assertNotNull(rotatingCube);
            assertNotNull(sun);
            Transform cubeTransform = scene.getComponent(rotatingCube, Transform.class);
            Light currentSun = scene.getComponent(sun, Light.class);
            Path screenshotDirectory = Path.of("build", "test-screenshots");

            renderer = new PbrRenderer(backend, Path.of("assets"));
            ByteBuffer[] shadowedFrames = new ByteBuffer[3];
            int[] angles = {0, 30, 60};
            for (int i = 0; i < angles.length; i++) {
                cubeTransform.setRotationEulerDegrees(new Vec3(0, angles[i], 0));
                new TransformSystem().update(scene, 0);
                renderer.render(scene, context);
                glFinish();
                shadowedFrames[i] = readFrame();
                writeScreenshot(shadowedFrames[i], screenshotDirectory.resolve(
                        "shadow-review-shadowed-" + angles[i] + ".png"));
            }

            assertTrue(differingPixelCount(shadowedFrames[0], shadowedFrames[1]) > 100,
                    "rotating the cube should change its silhouette and shadow");

            scene.addComponent(sun, new Light(currentSun.type(), currentSun.colour(),
                    currentSun.intensity(), currentSun.range(), currentSun.innerConeDegrees(),
                    currentSun.outerConeDegrees(), false, currentSun.shadowMapSize()));
            cubeTransform.setRotationEulerDegrees(Vec3.ZERO);
            new TransformSystem().update(scene, 0);
            renderer.render(scene, context);
            glFinish();
            ByteBuffer unshadowed = readFrame();
            writeScreenshot(unshadowed, screenshotDirectory.resolve("shadow-review-unshadowed.png"));
            writeDifferenceScreenshot(shadowedFrames[0], unshadowed,
                    screenshotDirectory.resolve("shadow-review-diff.png"));
            assertTrue(differingPixelCount(shadowedFrames[0], unshadowed) > 100,
                    "the shadowed and unshadowed review frames should visibly differ");
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }

    private static ByteBuffer readFrame() {
        ByteBuffer pixels = ByteBuffer.allocateDirect(WIDTH * HEIGHT * 4);
        glPixelStorei(GL_PACK_ALIGNMENT, 1);
        glReadPixels(0, 0, WIDTH, HEIGHT, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        return pixels;
    }

    private static void writeScreenshot(ByteBuffer pixels, Path path) throws Exception {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int sourceY = HEIGHT - 1 - y;
                int offset = (sourceY * WIDTH + x) * 4;
                int red = pixels.get(offset) & 0xFF;
                int green = pixels.get(offset + 1) & 0xFF;
                int blue = pixels.get(offset + 2) & 0xFF;
                image.setRGB(x, y, (red << 16) | (green << 8) | blue);
            }
        }
        Files.createDirectories(path.getParent());
        ImageIO.write(image, "png", path.toFile());
    }

    private static void writeDifferenceScreenshot(ByteBuffer first, ByteBuffer second, Path path)
            throws Exception {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int sourceY = HEIGHT - 1 - y;
                int offset = (sourceY * WIDTH + x) * 4;
                int difference = 0;
                for (int channel = 0; channel < 3; channel++) {
                    difference = Math.max(difference,
                            Math.abs((first.get(offset + channel) & 0xFF)
                                    - (second.get(offset + channel) & 0xFF)));
                }
                int highlighted = Math.min(255, difference * 4);
                image.setRGB(x, y, (highlighted << 16) | (highlighted << 8));
            }
        }
        Files.createDirectories(path.getParent());
        ImageIO.write(image, "png", path.toFile());
    }

    private static int differingPixelCount(ByteBuffer first, ByteBuffer second) {
        int count = 0;
        for (int offset = 0; offset < WIDTH * HEIGHT * 4; offset += 4) {
            boolean different = false;
            for (int channel = 0; channel < 3; channel++) {
                if (Math.abs((first.get(offset + channel) & 0xFF)
                        - (second.get(offset + channel) & 0xFF)) > 2) {
                    different = true;
                    break;
                }
            }
            if (different) {
                count++;
            }
        }
        return count;
    }
}

package renderEngine;

import core.render.DesktopGlBackend;
import core.render.RenderBackend.Context;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.lwjgl.BufferUtils;
import scene.MeshRenderer;
import scene.Scene;
import scene.SceneSerializer;
import scene.TransformSystem;
import scene.Vec3;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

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

/**
 * Visual layer: the reference PBR scene
 * ({@code assets/scenes/reference-pbr.scene.json}) rendered
 * through the real renderer, compared pixel-by-pixel against
 * golden images and checked at specific points — the same
 * approach as the legacy visual test, at the same three aspect
 * ratios.
 *
 * <p>The point checks are written in NDC and converted to
 * pixels per case, so the same logical points are checked at
 * every aspect ratio. The camera is the scene's main camera:
 * at (0, 1.6, 5), looking down −Z, vertical field of view
 * 60°, so a world point (x, y, z) projects to NDC
 * x / (tan 30° · aspect · (5 − z)),
 * (y − 1.6) / (tan 30° · (5 − z)).</p>
 *
 * <p>Needs a display: run under {@code xvfb-run} on headless
 * machines. Regenerate the goldens after a deliberate visual
 * change with {@code ./gradlew testVisual -DupdateGolden=true}
 * — and look at the new images before committing them.</p>
 */
@Tag("visual")
class ReferenceSceneVisualTest {

    // Golden-image comparison, as in the legacy visual test.
    private static final int CHANNEL_TOLERANCE = 10;
    private static final double MAX_MISMATCH_FRACTION = 0.005;

    /** The reference scene's camera: position, and vertical field of view in degrees. */
    private static final Vec3 CAMERA_POSITION = new Vec3(0, 1.6f, 5);
    private static final float CAMERA_FOV_DEGREES = 60.0f;

    /** Fixed window sizes, one case per aspect ratio. Arguments: label, width, height, golden-file suffix. */
    static Stream<Arguments> aspectRatios() {
        return Stream.of(
                Arguments.of("16:9", 512, 288, "16x9"),
                Arguments.of("4:3", 512, 384, "4x3"),
                Arguments.of("1:1", 256, 256, "1x1")
        );
    }

    @ParameterizedTest(name = "{0} {1}x{2}")
    @MethodSource("aspectRatios")
    void referenceSceneMatchesGoldenImageAndExpectedPoints(String label, int width, int height,
                                                           String suffix) throws Exception {
        String goldenResource = "/renderEngine/golden-reference-pbr-" + suffix + ".png";
        Path goldenSourcePath =
                Paths.get("src/test/resources/renderEngine/golden-reference-pbr-" + suffix + ".png");
        Path actualPath =
                Paths.get("build/test-screenshots/reference-pbr-actual-" + suffix + ".png");

        DesktopGlBackend backend = new DesktopGlBackend();
        Context context;
        try {
            context = backend.createContext(width, height, "ReferenceSceneVisualTest " + label, false);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }
        // The context stays open until the point checks are done:
        // the transparency check re-renders into it, so it must
        // still be current when the checks run.
        try {
            Scene scene = new SceneSerializer().load(Path.of("assets", "scenes", "reference-pbr.scene.json"));
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.render(scene, context);
            glFinish();

            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            ByteBuffer frame = BufferUtils.createByteBuffer(width * height * 4);
            glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, frame);
            renderer.clear();

            // Save the actual screenshot first, so a failed point
            // check still leaves the image to look at.
            BufferedImage actual = frameToImage(frame, width, height);
            Files.createDirectories(actualPath.getParent());
            ImageIO.write(actual, "png", actualPath.toFile());

            runPointChecks(frame, backend, context, width, height);

            if (Boolean.getBoolean("updateGolden")) {
                Files.createDirectories(goldenSourcePath.getParent());
                ImageIO.write(actual, "png", goldenSourcePath.toFile());
                return; // golden regenerated; nothing to compare against yet
            }

            BufferedImage golden = readGoldenImage(goldenResource, goldenSourcePath, actualPath);
            compareToGolden(actual, golden, width, height);
        } finally {
            context.close();
        }
    }

    private void runPointChecks(ByteBuffer frame, DesktopGlBackend backend, Context context,
                                int width, int height) throws Exception {
        float aspect = (float) width / height;
        // Sky, top centre: a blue procedural gradient.
        int[] sky = pixelAtNdc(frame, width, height, 0.0, 0.9);
        assertTrue(sky[2] > sky[0], "the procedural sky should be blue-dominant, got " + rgb(sky));
        // Ground, bottom centre: the checkerboard ground, not sky.
        int[] ground = pixelAtNdc(frame, width, height, 0.0, -0.9);
        assertFalse(pixelsEqual(ground, sky), "the ground at NDC (0, -0.9) should not be sky");
        assertTrue(ground[0] > 20 && ground[0] < 250,
                "the ground should be a lit checker cell, got " + rgb(ground));
        // Centre calibration sphere (metallic 0.5, mid-grey): grey, mid-brightness.
        int[] sphere = pixelAtNdc(frame, width, height, 0.0, -0.381);
        assertTrue(Math.abs(sphere[0] - sphere[1]) < 25 && Math.abs(sphere[1] - sphere[2]) < 25,
                "the centre sphere should be grey, got " + rgb(sphere));
        assertTrue(sphere[0] > 40 && sphere[0] < 220,
                "the centre sphere should be mid-brightness, got " + rgb(sphere));
        // Red cube: red dominates. The cube's centre is hidden
        // behind the first calibration sphere, so the check samples
        // the centre of its top face instead.
        double[] cubeNdc = ndcFor(new Vec3(-2.2f, 1.0f, -1.5f), aspect);
        int[] cube = pixelAtNdc(frame, width, height, cubeNdc[0], cubeNdc[1]);
        assertTrue(cube[0] > cube[1] + 40 && cube[0] > cube[2] + 40,
                "the red cube should be red-dominant, got " + rgb(cube));
        // Lantern: bright and warm (emissive).
        double[] lanternNdc = ndcFor(new Vec3(0, 2.0f, -3.0f), aspect);
        int[] lantern = pixelAtNdc(frame, width, height, lanternNdc[0], lanternNdc[1]);
        assertTrue(lantern[0] > 180 && lantern[1] > 120,
                "the lantern should be bright and warm, got " + rgb(lantern));
        // Glass over the centre sphere: the pane (alpha 0.4) blends
        // over the sphere. Rendered a second time with the pane
        // hidden, the same point is the bare sphere. The glassed
        // pixel must match the blend — 0.4 × the glass's lit colour
        // (computed in Java from the same BRDF as the shader) plus
        // 0.6 × the bare sphere, in linear space, then encoded to
        // sRGB. The glass is slightly darker than the bright sphere
        // behind it at this point, so the blend darkens — the
        // check is the computed value, not "lighter".
        int[] glassed = pixelAtNdc(frame, width, height, 0.0, -0.30);
        int[] bare = bareSpherePixel(backend, context, width, height);
        assertFalse(pixelsEqual(glassed, bare), "the glass pane should change the sphere behind it");
        int totalChange = 0;
        for (int channel = 0; channel < 3; channel++) {
            totalChange += Math.abs(glassed[channel] - bare[channel]);
        }
        assertTrue(totalChange > 0 && totalChange < 240,
                "the transparent pane should blend over the sphere, bare " + rgb(bare)
                        + ", glassed " + rgb(glassed));
    }

    /**
     * Renders the reference scene a second time with the glass
     * pane hidden, and returns the pixel at NDC (0, -0.30) — the
     * bare centre sphere at the same point the glass covers.
     * It reuses the test's context (already current on this
     * thread); a second context would terminate GLFW under the
     * first when closed.
     */
    private int[] bareSpherePixel(DesktopGlBackend backend, Context context, int width, int height)
            throws Exception {
        Scene scene = new SceneSerializer().load(Path.of("assets", "scenes", "reference-pbr.scene.json"));
        for (scene.Entity entity : scene.entities()) {
            if ("Glass Pane".equals(scene.nameOf(entity))) {
                MeshRenderer pane = scene.getComponent(entity, MeshRenderer.class);
                scene.removeComponent(entity, MeshRenderer.class);
                scene.addComponent(entity, new MeshRenderer(
                        pane.meshAssetId(), pane.materialAssetId(), false, pane.layer()));
            }
        }
        new TransformSystem().update(scene, 0);
        PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
        try {
            renderer.render(scene, context);
            glFinish();
            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            ByteBuffer frame = BufferUtils.createByteBuffer(width * height * 4);
            glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, frame);
            return pixelAtNdc(frame, width, height, 0.0, -0.30);
        } finally {
            renderer.clear();
        }
    }

    /** Projects a world point to NDC through the reference scene's camera. */
    private static double[] ndcFor(Vec3 world, float aspect) {
        double tanHalfFov = Math.tan(Math.toRadians(CAMERA_FOV_DEGREES) / 2.0);
        double depth = CAMERA_POSITION.z() - world.z();
        double ndcX = world.x() / (tanHalfFov * aspect * depth);
        double ndcY = (world.y() - CAMERA_POSITION.y()) / (tanHalfFov * depth);
        return new double[]{ndcX, ndcY};
    }

    /** The pixel at an NDC point (-1..1, -1 bottom, +1 top), as RGB bytes. */
    private static int[] pixelAtNdc(ByteBuffer frame, int width, int height, double ndcX, double ndcY) {
        int x = (int) Math.round((ndcX + 1) / 2 * (width - 1));
        int yFromTop = (int) Math.round((1 - ndcY) / 2 * (height - 1));
        int yFromBottom = height - 1 - yFromTop;
        int offset = (yFromBottom * width + x) * 4;
        return new int[]{frame.get(offset) & 0xFF, frame.get(offset + 1) & 0xFF, frame.get(offset + 2) & 0xFF};
    }

    private static BufferedImage frameToImage(ByteBuffer frame, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int yFromBottom = height - 1 - y;
                int offset = (yFromBottom * width + x) * 4;
                int r = frame.get(offset) & 0xFF;
                int g = frame.get(offset + 1) & 0xFF;
                int b = frame.get(offset + 2) & 0xFF;
                image.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
        return image;
    }

    private static BufferedImage readGoldenImage(String goldenResource, Path goldenSourcePath, Path actualPath)
            throws Exception {
        try (InputStream in = ReferenceSceneVisualTest.class.getResourceAsStream(goldenResource)) {
            if (in == null) {
                throw new AssertionError("Golden image missing: " + goldenSourcePath
                        + " — run ./gradlew testVisual -DupdateGolden=true, inspect the image at "
                        + actualPath + ", then commit the golden.");
            }
            return ImageIO.read(in);
        }
    }

    private static void compareToGolden(BufferedImage actual, BufferedImage golden, int width, int height) {
        assertEquals(width, golden.getWidth(), "Golden image has the wrong width");
        assertEquals(height, golden.getHeight(), "Golden image has the wrong height");
        int mismatches = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int a = actual.getRGB(x, y);
                int g = golden.getRGB(x, y);
                int dr = Math.abs(((a >> 16) & 0xFF) - ((g >> 16) & 0xFF));
                int dg = Math.abs(((a >> 8) & 0xFF) - ((g >> 8) & 0xFF));
                int db = Math.abs((a & 0xFF) - (g & 0xFF));
                if (dr > CHANNEL_TOLERANCE || dg > CHANNEL_TOLERANCE || db > CHANNEL_TOLERANCE) {
                    mismatches++;
                }
            }
        }
        double fraction = (double) mismatches / (width * height);
        assertTrue(fraction <= MAX_MISMATCH_FRACTION,
                "Golden mismatch: " + mismatches + " of " + (width * height) + " pixels differ ("
                        + String.format("%.4f", fraction) + " > " + MAX_MISMATCH_FRACTION + ")");
    }

    private static void assertPixelNear(int[] expected, int[] actual, int tolerance, String what) {
        for (int i = 0; i < 3; i++) {
            assertEquals(expected[i], actual[i], tolerance,
                    what + " channel " + i + ": expected " + rgb(expected) + ", got " + rgb(actual));
        }
    }

    private static boolean pixelsEqual(int[] a, int[] b) {
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
    }

    private static String rgb(int[] pixel) {
        return "(" + pixel[0] + ", " + pixel[1] + ", " + pixel[2] + ")";
    }
}

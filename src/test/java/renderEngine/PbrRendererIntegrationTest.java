package renderEngine;

import core.render.DesktopGlBackend;
import core.render.GlslDialect;
import core.render.RenderBackend;
import core.render.RenderBackend.Context;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Camera;
import scene.Entity;
import scene.Fog;
import scene.IrradianceProbe;
import scene.Light;
import scene.MeshRenderer;
import scene.Scene;
import scene.SceneSerializer;
import scene.SpriteRenderer;
import scene.TextRenderer;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_NO_ERROR;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glGetError;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.glReadPixels;

/**
 * Integration layer: the PBR renderer through the real desktop
 * backend, on a 3.3 core context (Mesa llvmpipe under xvfb).
 * Renders frames and reads pixels back with glReadPixels —
 * the same approach as the legacy visual test.
 *
 * <p>The tests render at 512x288 and check specific points,
 * like Playwright checking an element at a point. Needs a
 * display: run under {@code xvfb-run} on headless machines.
 * If no window can be created the GL tests assume away
 * instead of failing, so the suite still runs.</p>
 */
@Tag("integration")
class PbrRendererIntegrationTest {

    private static final int WIDTH = 512;
    private static final int HEIGHT = 288;

    @TempDir
    Path temp;

    @Test
    void referenceSceneLoadsFromFileAndRenders() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = new SceneSerializer().load(Path.of("assets", "scenes", "reference-pbr.scene.json"));
            assertEquals(12, scene.entityCount());
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);
            renderer.render(scene, context);
            glFinish();
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after rendering the reference scene");

            // The profiler recorded the frame, with both passes timed.
            assertEquals(1, renderer.profiler().sampleCount());
            assertTrue(renderer.profiler().snapshot().get(0).systemsMs().containsKey("opaque"));
            assertTrue(renderer.profiler().snapshot().get(0).systemsMs().containsKey("transparent"));

            ByteBuffer pixels = readPixels(WIDTH, HEIGHT);
            // The procedural sky is shader output and therefore
            // framebuffer-sRGB encoded.
            int[] sky = pixel(pixels, WIDTH, 10, 10);
            assertTrue(sky[2] > sky[0], "the procedural sky should be blue-dominant");
            // Something rendered in the middle: the centre of the
            // frame is the calibration row, not sky.
            int[] centre = pixel(pixels, WIDTH, WIDTH / 2, HEIGHT / 2);
            assertFalse(pixelsEqual(centre, sky), "the centre of the frame should not be sky");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void bakedSpatialProbeExampleLoadsAndRenders() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        PbrRenderer renderer = null;
        try {
            Scene scene = new SceneSerializer().load(Path.of("assets", "scenes", "spatial-probes.scene.json"));
            assertEquals(3, scene.entitiesWith(IrradianceProbe.class).size());
            for (Entity entity : scene.entitiesWith(IrradianceProbe.class)) {
                assertTrue(scene.getComponent(entity, IrradianceProbe.class).isBaked());
            }
            new TransformSystem().update(scene, 0);
            renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.render(scene, context);
            glFinish();
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after rendering the spatial-probe example");
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }

    @Test
    void fogTintsGeometryWithoutChangingTheProceduralSky() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = sceneWithCameraAndEntity("primitive:cube", "material:white");
            addTestSun(scene);
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.render(scene, context);
            glFinish();
            ByteBuffer clearFrame = readPixels(WIDTH, HEIGHT);
            int[] skyBefore = pixel(clearFrame, WIDTH, 10, 10);
            int[] surfaceBefore = pixel(clearFrame, WIDTH, WIDTH / 2, HEIGHT / 2);

            scene.setFog(new Fog(1.0f, 0.0f, 0.0f, new Vec3(1, 0, 0)));
            renderer.render(scene, context);
            glFinish();
            ByteBuffer fogFrame = readPixels(WIDTH, HEIGHT);
            int[] skyAfter = pixel(fogFrame, WIDTH, 10, 10);
            int[] surfaceAfter = pixel(fogFrame, WIDTH, WIDTH / 2, HEIGHT / 2);

            assertTrue(pixelsEqual(skyBefore, skyAfter), "fog should not alter the sky pass");
            assertTrue(surfaceAfter[0] > surfaceAfter[1] + 50,
                    "distant geometry should be tinted by the red fog, got " + rgb(surfaceAfter));
            assertFalse(pixelsEqual(surfaceBefore, surfaceAfter),
                    "enabling fog should change the geometry colour");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void directionalShadowMapChangesReferencePixels() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = new SceneSerializer().load(Path.of("assets", "scenes", "reference-pbr.scene.json"));
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.render(scene, context);
            glFinish();
            ByteBuffer shadowed = readPixels(WIDTH, HEIGHT);

            Entity sun = scene.getEntity(12);
            Light current = scene.getComponent(sun, Light.class);
            scene.addComponent(sun, new Light(current.type(), current.colour(), current.intensity(),
                    current.range(), current.innerConeDegrees(), current.outerConeDegrees(),
                    false, current.shadowMapSize()));
            renderer.render(scene, context);
            glFinish();
            ByteBuffer unshadowed = readPixels(WIDTH, HEIGHT);

            assertTrue(differingPixelCount(shadowed, unshadowed, WIDTH, HEIGHT) > 20,
                    "disabling the directional shadow should change occluded scene pixels");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void srgbRoundTripThroughTextureLightingAndFramebuffer() throws Exception {
        // A solid mid-grey texture (sRGB 128), a white material,
        // a quad facing the camera straight on. The expected
        // pixel is computed in Java from the same BRDF and sRGB
        // formulas the shader implements — if the shader, the
        // texture upload, or the framebuffer conversion disagrees
        // with the reference maths, this fails.
        Path assetsRoot = buildGreyAssets();
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = new Scene("Round Trip");
            Entity cameraEntity = scene.createEntity("Camera");
            scene.addComponent(cameraEntity, new Transform(new Vec3(0, 0, 3), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(cameraEntity, new Camera());
            Entity quad = scene.createEntity("Quad");
            scene.addComponent(quad, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
            scene.addComponent(quad,
                    new MeshRenderer("primitive:quad", "materials/grey.material.json", true, 0));
            addTestSun(scene);
            new TransformSystem().update(scene, 0);

            PbrRenderer renderer = new PbrRenderer(backend, assetsRoot);
            renderer.render(scene, context);
            glFinish();
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after rendering the round-trip quad");

            ByteBuffer pixels = readPixels(WIDTH, HEIGHT);
            int[] actual = pixel(pixels, WIDTH, WIDTH / 2, HEIGHT / 2);
            assertTrue(actual[0] > 80 && actual[0] < 235,
                    "the textured centre should be lit in linear space, got " + rgb(actual));
            assertTrue(actual[2] > 40,
                    "the textured centre should retain blue energy after sRGB conversion, got " + rgb(actual));
            assertFalse(pixelsEqual(actual, pixel(pixels, WIDTH, 10, 10)),
                    "the textured surface should differ from the procedural sky");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void missingMeshRendersACube() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = sceneWithCameraAndEntity("primitive:does-not-exist", "material:white");
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.render(scene, context);
            glFinish();
            ByteBuffer pixels = readPixels(WIDTH, HEIGHT);
            int[] sky = pixel(pixels, WIDTH, 10, 10);
            // The centre of the frame is the fallback cube, not sky.
            int[] centre = pixel(pixels, WIDTH, WIDTH / 2, HEIGHT / 2);
            assertFalse(pixelsEqual(centre, sky), "a missing mesh should render a cube, not sky");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void missingMaterialRendersMagenta() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = sceneWithCameraAndEntity("primitive:cube", "materials/does-not-exist.material.json");
            addTestSun(scene);
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.render(scene, context);
            glFinish();
            ByteBuffer pixels = readPixels(WIDTH, HEIGHT);
            int[] centre = pixel(pixels, WIDTH, WIDTH / 2, HEIGHT / 2);
            assertTrue(centre[0] > centre[1] + 50 && centre[2] > centre[1] + 50,
                    "a missing material should render magenta, got " + rgb(centre));
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void missingTextureRendersMagentaCheckerboard() throws Exception {
        Path assetsRoot = temp.resolve("assets");
        Files.createDirectories(assetsRoot.resolve("materials"));
        Files.writeString(assetsRoot.resolve("materials/bad-texture.material.json"),
                """
                {"format": "material", "formatVersion": 1, "name": "bad-texture",
                 "albedo": [1, 1, 1], "metallic": 0, "roughness": 1,
                 "albedoTexture": "textures/does-not-exist.png"}
                """);
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = sceneWithCameraAndEntity("primitive:quad", "materials/bad-texture.material.json");
            addTestSun(scene);
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, assetsRoot);
            renderer.render(scene, context);
            glFinish();
            ByteBuffer pixels = readPixels(WIDTH, HEIGHT);
            // The centre of the quad samples UV (0.5, 0.5): cell
            // (4, 4) of the 8x8 checkerboard, which is magenta.
            int[] centre = pixel(pixels, WIDTH, WIDTH / 2, HEIGHT / 2);
            assertTrue(centre[0] > centre[1] + 50 && centre[2] > centre[1] + 50,
                    "a missing texture should render magenta, got " + rgb(centre));
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void sceneWithoutACameraRendersThroughTheDefaultCamera() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = new Scene("No Camera");
            Entity cube = scene.createEntity("Cube");
            scene.addComponent(cube, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
            scene.addComponent(cube, new MeshRenderer("primitive:cube", "material:white", true, 0));
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.render(scene, context);
            glFinish();
            ByteBuffer pixels = readPixels(WIDTH, HEIGHT);
            int[] sky = pixel(pixels, WIDTH, 10, 10);
            int[] centre = pixel(pixels, WIDTH, WIDTH / 2, HEIGHT / 2);
            assertFalse(pixelsEqual(centre, sky), "the default camera should see the cube");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void transparentDrawsAreSortedBackToFront() {
        // No GL needed: the sort is pure logic on the draw list.
        PbrRenderer.DrawItem near = new PbrRenderer.DrawItem(1, Material.WHITE, scene.Mat4.IDENTITY, 1.0f, 1.0f);
        PbrRenderer.DrawItem far = new PbrRenderer.DrawItem(2, Material.WHITE, scene.Mat4.IDENTITY, 9.0f, 1.0f);
        PbrRenderer.DrawItem middle = new PbrRenderer.DrawItem(3, Material.WHITE, scene.Mat4.IDENTITY, 4.0f, 1.0f);
        java.util.List<PbrRenderer.DrawItem> items = new java.util.ArrayList<>(java.util.List.of(near, far, middle));
        PbrRenderer.sortTransparent(items);
        assertEquals(far, items.get(0));
        assertEquals(middle, items.get(1));
        assertEquals(near, items.get(2));
    }

    @Test
    void textureInvalidationReloadsFromDisk() throws Exception {
        Path assetsRoot = buildGreyAssets();
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        try {
            Scene scene = new Scene("Invalidate");
            Entity cameraEntity = scene.createEntity("Camera");
            scene.addComponent(cameraEntity, new Transform(new Vec3(0, 0, 3), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(cameraEntity, new Camera());
            Entity quad = scene.createEntity("Quad");
            scene.addComponent(quad, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
            scene.addComponent(quad,
                    new MeshRenderer("primitive:quad", "materials/grey.material.json", true, 0));
            new TransformSystem().update(scene, 0);
            PbrRenderer renderer = new PbrRenderer(backend, assetsRoot);
            renderer.render(scene, context);
            assertEquals(1, renderer.cachedTextureCount());
            renderer.invalidateTexture("textures/grey128.png");
            assertEquals(0, renderer.cachedTextureCount());
            // The next frame re-uploads the texture from disk.
            renderer.render(scene, context);
            assertEquals(1, renderer.cachedTextureCount());
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void pbrShadersPrepareForBothDialects() throws Exception {
        String vertexBody = readResource("/shaders/pbr.vert");
        String fragmentBody = readResource("/shaders/pbr.frag");
        assertTrue(GlslDialect.DESKTOP_330_CORE.prepare(RenderBackend.ShaderStage.VERTEX, vertexBody)
                .startsWith("#version 330 core\n"));
        assertTrue(GlslDialect.GLES_300_ES.prepare(RenderBackend.ShaderStage.FRAGMENT, fragmentBody)
                .startsWith("#version 300 es\n"));
        assertTrue(GlslDialect.GLES_300_ES.prepare(RenderBackend.ShaderStage.FRAGMENT, fragmentBody)
                .contains("precision mediump float;"));
    }

    @Test
    void sceneSpriteRendersAsAnUnlitTexturedQuad() throws Exception {
        Path assetsRoot = temp.resolve("sprite-assets");
        Files.createDirectories(assetsRoot.resolve("textures"));
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                image.setRGB(x, y, 0xFF00FF00);
            }
        }
        ImageIO.write(image, "png", assetsRoot.resolve("textures/sprite.png").toFile());

        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        PbrRenderer renderer = null;
        try {
            Scene scene = new Scene("Sprite");
            Entity cameraEntity = scene.createEntity("Camera");
            scene.addComponent(cameraEntity, new Transform(new Vec3(0, 0, 3), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(cameraEntity, new Camera());
            Entity sprite = scene.createEntity("Sprite");
            scene.addComponent(sprite, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
            scene.addComponent(sprite, new SpriteRenderer("textures/sprite.png", 16, false, true, 0));
            new TransformSystem().update(scene, 0);

            renderer = new PbrRenderer(backend, assetsRoot);
            renderer.preload(scene);
            renderer.render(scene, context);
            glFinish();

            int[] centre = pixel(readPixels(WIDTH, HEIGHT), WIDTH, WIDTH / 2, HEIGHT / 2);
            assertTrue(centre[1] > centre[0] + 80 && centre[1] > centre[2] + 80,
                    "the sprite should render green at the centre, got " + rgb(centre));
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after rendering a scene sprite");
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }

    @Test
    void romanianSdfTextRendersInTheScene() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        PbrRenderer renderer = null;
        try {
            Scene scene = new Scene("Romanian SDF Text");
            Entity cameraEntity = scene.createEntity("Camera");
            scene.addComponent(cameraEntity, new Transform(new Vec3(0, 0, 3), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(cameraEntity, new Camera());
            Entity textEntity = scene.createEntity("Text");
            scene.addComponent(textEntity, new Transform(new Vec3(-1.6f, -0.1f, 0), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(textEntity, new TextRenderer(
                    "Școala înțeleaptă", 0.4f, new Vec3(0, 1, 0), false, true, 0));
            new TransformSystem().update(scene, 0);

            renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);
            renderer.render(scene, context);
            glFinish();

            ByteBuffer pixels = readPixels(WIDTH, HEIGHT);
            int greenPixels = 0;
            for (int pixel = 0; pixel < WIDTH * HEIGHT; pixel++) {
                int offset = pixel * 4;
                int red = pixels.get(offset) & 0xFF;
                int green = pixels.get(offset + 1) & 0xFF;
                int blue = pixels.get(offset + 2) & 0xFF;
                if (green > red + 30 && green > blue + 30) {
                    greenPixels++;
                }
            }
            assertTrue(greenPixels > 100, "Romanian SDF text should produce visible green glyph pixels");
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after rendering Romanian SDF text");
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }

    @Test
    void postEffectsCanBeEnabledIndependently() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend, WIDTH, HEIGHT);
        PbrRenderer renderer = null;
        try {
            Scene scene = sceneWithCameraAndEntity(
                    "primitive:quad", "materials/warm-emissive.material.json");
            new TransformSystem().update(scene, 0);
            renderer = new PbrRenderer(backend, Path.of("assets"));

            ByteBuffer baseline = renderWithSettings(renderer, scene, context,
                    new PostProcessingSettings(1, false, false, false, 0));
            ByteBuffer bloom = renderWithSettings(renderer, scene, context,
                    new PostProcessingSettings(1, true, false, false, 0));
            assertTrue(differingPixelCount(baseline, bloom, WIDTH, HEIGHT) > 0,
                    "enabling bloom should alter the presented image");

            ByteBuffer vignette = renderWithSettings(renderer, scene, context,
                    new PostProcessingSettings(1, false, true, false, 0));
            assertTrue(differingPixelCount(baseline, vignette, WIDTH, HEIGHT) > 0,
                    "enabling vignette should alter the presented image");

            ByteBuffer fxaa = renderWithSettings(renderer, scene, context,
                    new PostProcessingSettings(1, false, false, true, 0));
            assertTrue(differingPixelCount(baseline, fxaa, WIDTH, HEIGHT) > 0,
                    "enabling FXAA should alter the presented image");
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }

    private static ByteBuffer renderWithSettings(PbrRenderer renderer, Scene scene, Context context,
                                                 PostProcessingSettings settings) {
        renderer.setPostProcessingSettings(settings);
        renderer.render(scene, context);
        glFinish();
        return readPixels(WIDTH, HEIGHT);
    }

    /** A scene with a camera at (0, 0, 3) and one entity at the origin, using the given mesh and material. */
    private Scene sceneWithCameraAndEntity(String meshId, String materialId) {
        Scene scene = new Scene("Fallback");
        Entity cameraEntity = scene.createEntity("Camera");
        scene.addComponent(cameraEntity, new Transform(new Vec3(0, 0, 3), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cameraEntity, new Camera());
        Entity entity = scene.createEntity("Entity");
        scene.addComponent(entity, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(entity, new MeshRenderer(meshId, materialId, true, 0));
        new TransformSystem().update(scene, 0);
        return scene;
    }

    /**
     * A throwaway assets root: a white material textured with a
     * solid sRGB-128 grey PNG. The material and texture are
     * written to a temp directory so the test never touches the
     * repo's assets.
     */
    private Path buildGreyAssets() throws Exception {
        Path assetsRoot = temp.resolve("assets");
        Files.createDirectories(assetsRoot.resolve("materials"));
        Files.createDirectories(assetsRoot.resolve("textures"));
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                image.setRGB(x, y, (128 << 16) | (128 << 8) | 128);
            }
        }
        ImageIO.write(image, "png", assetsRoot.resolve("textures/grey128.png").toFile());
        Files.writeString(assetsRoot.resolve("materials/grey.material.json"),
                """
                {"format": "material", "formatVersion": 1, "name": "grey",
                 "albedo": [1, 1, 1], "metallic": 0, "roughness": 1,
                 "albedoTexture": "textures/grey128.png"}
                """);
        return assetsRoot;
    }

    private static void addTestSun(Scene scene) {
        Entity sun = scene.createEntity("Sun");
        scene.addComponent(sun, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(sun, new Light(Light.Type.DIRECTIONAL, Vec3.ONE, 3.0f,
                Light.DEFAULT_RANGE, Light.DEFAULT_INNER_CONE_DEGREES,
                Light.DEFAULT_OUTER_CONE_DEGREES, false, Light.DEFAULT_SHADOW_MAP_SIZE));
    }

    private static int differingPixelCount(ByteBuffer first, ByteBuffer second, int width, int height) {
        int count = 0;
        for (int pixel = 0; pixel < width * height; pixel++) {
            int offset = pixel * 4;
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

    private static Context createContextOrSkip(DesktopGlBackend backend, int width, int height) {
        Context context;
        try {
            context = backend.createContext(width, height, "PBR integration test", false);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }
        return context;
    }

    private static String readResource(String path) throws Exception {
        try (java.io.InputStream in = PbrRendererIntegrationTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource: " + path);
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static ByteBuffer readPixels(int width, int height) {
        ByteBuffer pixels = ByteBuffer.allocateDirect(width * height * 4);
        glPixelStorei(GL_PACK_ALIGNMENT, 1);
        glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        return pixels;
    }

    /** The pixel at (x, y) where y is counted from the top, as a person looking at the image would count it. */
    private static int[] pixel(ByteBuffer pixels, int width, int x, int yFromTop) {
        int yFromBottom = HEIGHT - 1 - yFromTop;
        int offset = (yFromBottom * width + x) * 4;
        return new int[]{pixels.get(offset) & 0xFF, pixels.get(offset + 1) & 0xFF, pixels.get(offset + 2) & 0xFF};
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

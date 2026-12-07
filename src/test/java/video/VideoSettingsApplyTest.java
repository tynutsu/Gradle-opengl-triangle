package video;

import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import renderEngine.PbrRenderer;
import scene.Scene;
import scene.SceneSerializer;
import scene.TransformSystem;
import video.VideoSettings.QualityPreset;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
 * Integration layer: the video settings against the real
 * desktop backend (Mesa llvmpipe under xvfb) — applying
 * presets to a live renderer, rendering the reference scene
 * at each preset, switching window modes, and running the
 * first-run benchmark for real. Needs a display: run under
 * {@code xvfb-run}. If no window can be created the GL tests
 * assume away instead of failing.
 *
 * <p>Exclusive fullscreen is not switched here: headless
 * mode switches are a manual checklist (§7.10 — "fullscreen
 * may be skipped headlessly"). Borderless is the safest
 * "fullscreen" on laptops with odd drivers (§7.4) and is
 * switched here instead.</p>
 */
@Tag("integration")
public class VideoSettingsApplyTest {

    private static final int WIDTH = 512;
    private static final int HEIGHT = 288;

    @Test
    void lowPresetAppliesAndRendersTheReferenceScene() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = createContextOrSkip(backend);
        try {
            Scene scene = loadReferenceScene();
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);

            VideoSettings settings = new VideoSettings();
            settings.applyPreset(QualityPreset.LOW);
            settings.apply(context, renderer);

            assertFalse(renderer.shadowsEnabled());
            assertEquals(0.75f, renderer.renderScale());
            assertEquals(60.0f, renderer.viewDistanceMetres());
            assertEquals(0.5f, renderer.fogDensityScale());
            assertEquals(1024, renderer.shadowMapSizeCap());
            assertFalse(renderer.postProcessingSettings().bloom());
            assertFalse(renderer.postProcessingSettings().fxaa());
            assertEquals(0, renderer.postProcessingSettings().msaaSamples());

            renderer.render(scene, context);
            glFinish();
            assertEquals(GL_NO_ERROR, glGetError(), "GL error after rendering at LOW");

            // The render-scale path upscales: the centre of the
            // frame is scene, not sky. Read before the swap —
            // after it the back buffer is undefined.
            ByteBuffer pixels = readPixels();
            int[] sky = pixel(pixels, 10, 10);
            int[] centre = pixel(pixels, WIDTH / 2, HEIGHT / 2);
            assertFalse(pixelsEqual(centre, sky), "the centre of the frame should not be sky");
            context.swapBuffers();
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void mediumPresetAppliesAndRendersWithoutError() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = createContextOrSkip(backend);
        try {
            Scene scene = loadReferenceScene();
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);

            VideoSettings settings = new VideoSettings();
            settings.applyPreset(QualityPreset.MEDIUM);
            settings.setFieldOfView(90.0f);
            settings.apply(context, renderer);

            assertTrue(renderer.shadowsEnabled());
            assertEquals(1.0f, renderer.renderScale());
            assertEquals(120.0f, renderer.viewDistanceMetres());
            assertEquals(90.0f, renderer.fieldOfViewOverride());
            assertTrue(renderer.postProcessingSettings().fxaa());

            renderer.render(scene, context);
            context.swapBuffers();
            glFinish();
            assertEquals(GL_NO_ERROR, glGetError(), "GL error after rendering at MEDIUM with FOV 90");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void windowModesSwitchWithoutError() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = createContextOrSkip(backend);
        try {
            // VSync is a live call, not a stored flag.
            context.setVsync(false);
            context.setVsync(true);
            // Borderless, then back to windowed at the old size.
            context.setWindowMode(RenderBackend.WINDOW_MODE_BORDERLESS, WIDTH, HEIGHT);
            context.setWindowMode(RenderBackend.WINDOW_MODE_WINDOWED, WIDTH, HEIGHT);
            glFinish();
            assertEquals(GL_NO_ERROR, glGetError(), "GL error after window-mode switches");
        } finally {
            context.close();
        }
    }

    @Test
    void supportedVideoModesAreSortedWithANativeMode() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = createContextOrSkip(backend);
        try {
            List<RenderBackend.VideoMode> modes = context.supportedVideoModes();
            assertFalse(modes.isEmpty(), "xvfb should expose at least one video mode");
            for (int i = 1; i < modes.size(); i++) {
                int previous = modes.get(i - 1).width() * modes.get(i - 1).height();
                int current = modes.get(i).width() * modes.get(i).height();
                assertTrue(current >= previous, "video modes must be sorted by pixel count");
            }
            assertTrue(modes.stream().anyMatch(RenderBackend.VideoMode::recommended),
                    "one mode should be marked recommended (native)");
        } finally {
            context.close();
        }
    }

    @Test
    void benchmarkRunsOnTheReferenceSceneAndPicksAPreset() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = createContextOrSkip(backend);
        try {
            Scene scene = loadReferenceScene();
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);

            VideoBenchmark.BenchmarkResult result = VideoBenchmark.run(
                    renderer, scene, context, new VideoSettings(), 600);
            assertFalse(result.failed(), "benchmark failed: " + result.failureReason());
            assertTrue(result.preset() != null, "benchmark must pick a preset");
            assertFalse(result.avgFrameMs().isEmpty(), "benchmark must measure at least one preset");
            // The renderer is left with the chosen preset
            // applied: its knobs match the preset's table row.
            VideoSettings chosen = new VideoSettings();
            chosen.applyPreset(result.preset());
            assertEquals(chosen.renderScale(), renderer.renderScale());
            assertEquals(chosen.shadows(), renderer.shadowsEnabled());
            assertEquals((float) chosen.viewDistance(), renderer.viewDistanceMetres());
            assertEquals(chosen.fogDensity(), renderer.fogDensityScale());
            renderer.clear();
        } finally {
            context.close();
        }
    }

    @Test
    void shadowsOffRendersWithoutError() throws Exception {
        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = createContextOrSkip(backend);
        try {
            Scene scene = loadReferenceScene();
            PbrRenderer renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);
            VideoSettings settings = new VideoSettings();
            settings.setShadows(false);
            settings.apply(context, renderer);
            renderer.render(scene, context);
            context.swapBuffers();
            glFinish();
            assertEquals(GL_NO_ERROR, glGetError(), "GL error after rendering with shadows off");
            renderer.clear();
        } finally {
            context.close();
        }
    }

    private static Scene loadReferenceScene() throws Exception {
        Scene scene = new SceneSerializer().load(Path.of("assets", "scenes", "reference-pbr.scene.json"));
        new TransformSystem().update(scene, 0);
        return scene;
    }

    private static RenderBackend.Context createContextOrSkip(DesktopGlBackend backend) {
        RenderBackend.Context context;
        try {
            context = backend.createContext(WIDTH, HEIGHT, "Video settings test", false, true);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }
        return context;
    }

    private static ByteBuffer readPixels() {
        ByteBuffer pixels = ByteBuffer.allocateDirect(WIDTH * HEIGHT * 4);
        glPixelStorei(GL_PACK_ALIGNMENT, 1);
        glReadPixels(0, 0, WIDTH, HEIGHT, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        return pixels;
    }

    private static int[] pixel(ByteBuffer pixels, int x, int yFromTop) {
        int yFromBottom = HEIGHT - 1 - yFromTop;
        int offset = (yFromBottom * WIDTH + x) * 4;
        return new int[]{pixels.get(offset) & 0xFF, pixels.get(offset + 1) & 0xFF, pixels.get(offset + 2) & 0xFF};
    }

    private static boolean pixelsEqual(int[] a, int[] b) {
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
    }
}

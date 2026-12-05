package renderEngine;

import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import core.render.DesktopGlBackend;
import core.render.RenderBackend.Context;
import scene.Scene;
import scene.SceneSerializer;
import scene.TransformSystem;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.glFinish;

@Tag("integration")
class PbrRendererPerformanceTest {

    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private static final int WARMUP_FRAMES = 120;
    private static final int MEASURED_FRAMES = 6000;

    @Test
    void referenceSceneMaintainsSixtyFramesPerSecondAt1080p() throws Exception {
        assumeTrue("true".equalsIgnoreCase(System.getenv("RUN_RENDERER_PERFORMANCE_TEST")),
                "Set RUN_RENDERER_PERFORMANCE_TEST=true to run the hardware-specific benchmark");

        DesktopGlBackend backend = new DesktopGlBackend();
        Context context;
        try {
            context = backend.createContext(WIDTH, HEIGHT, "PBR 1080p performance test", false);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL performance test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }

        PbrRenderer renderer = null;
        try {
            Scene scene = new SceneSerializer().load(Path.of("assets", "scenes", "reference-pbr.scene.json"));
            new TransformSystem().update(scene, 0);
            renderer = new PbrRenderer(backend, Path.of("assets"));
            renderer.preload(scene);
            renderer.setPostProcessingSettings(
                    new PostProcessingSettings(1.0f, true, true, false, 4));

            for (int frame = 0; frame < WARMUP_FRAMES; frame++) {
                renderer.render(scene, context);
                glFinish();
            }
            long start = System.nanoTime();
            for (int frame = 0; frame < MEASURED_FRAMES; frame++) {
                renderer.render(scene, context);
                glFinish();
            }
            double elapsedSeconds = (System.nanoTime() - start) / 1_000_000_000.0;
            double framesPerSecond = MEASURED_FRAMES / elapsedSeconds;
            org.slf4j.LoggerFactory.getLogger(PbrRendererPerformanceTest.class)
                    .info("Reference scene at {}x{} averaged {} FPS on {}",
                            WIDTH, HEIGHT, String.format(Locale.ROOT, "%.1f", framesPerSecond),
                            context.versionString());
            assertTrue(framesPerSecond >= 60.0,
                    "Expected at least 60 FPS at 1080p, measured " + framesPerSecond);
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }
}

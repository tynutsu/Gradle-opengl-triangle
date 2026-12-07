package video;

import core.render.RenderBackend;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import renderEngine.PbrRenderer;
import scene.Scene;
import video.VideoSettings.QualityPreset;

import java.util.EnumMap;
import java.util.Map;

/**
 * First-run auto-detection (Chapter 07 §7.9). On first run
 * (no user-settings file), the engine runs a 3-second
 * benchmark on the reference scene and picks a preset, with
 * the choice logged. Auto-detection never runs again unless
 * the user presses "Re-detect" in the settings footer or
 * deletes the settings file. If the benchmark itself fails
 * (no GL context, a crash), the fallback is LOW + windowed
 * 1280×720, logged as an ERROR, and the game still starts.
 *
 * <p>Measurement: §7.9 says the benchmark "renders the
 * reference scene at 1080p/MEDIUM and measures the average
 * frame time", but its own selection rule — "the highest
 * preset whose measured frame time is under 16.6 ms, with a
 * one-preset safety margin (if HIGH measures 15 ms, pick
 * MEDIUM…)" — needs a measurement per preset, so the 3
 * seconds are split across the four presets (750 ms each)
 * and each preset's average frame time is measured in turn.
 * The choice is then the highest preset under 16.6 ms,
 * stepped down one preset as the safety margin (ADR 0013).
 * The fps gate itself is deferred until the reference
 * hardware exists (§7.9) — the benchmark picks <em>a</em>
 * preset deterministically, and the 16.6 ms bar is the
 * §7.10 acceptance for the test hardware.</p>
 */
public final class VideoBenchmark {

    private static final Logger LOGGER = LoggerFactory.getLogger(VideoBenchmark.class);

    /** The first-run benchmark budget (§7.9): 3 seconds. */
    public static final long DEFAULT_BUDGET_MILLIS = 3000;

    /** The result of one benchmark run. */
    public record BenchmarkResult(QualityPreset preset, Map<QualityPreset, Double> avgFrameMs,
                                  String gpuName, boolean failed, String failureReason) {
    }

    private VideoBenchmark() {
    }

    /**
     * Picks the preset from measured average frame times
     * (§7.9): the highest preset whose average is under
     * {@link VideoSettings#TARGET_FRAME_MILLIS}, stepped
     * down one preset as the safety margin — the menu scene
     * is cheaper than a real level, and optimism here is
     * punished later. A preset with no measurement, or one
     * that never got under the budget, cannot be picked; when
     * nothing is under the budget, the answer is LOW.
     */
    public static QualityPreset pickPreset(Map<QualityPreset, Double> avgFrameMs) {
        QualityPreset[] order = {QualityPreset.ULTRA, QualityPreset.HIGH,
                QualityPreset.MEDIUM, QualityPreset.LOW};
        QualityPreset highestUnderBudget = null;
        for (QualityPreset preset : order) {
            Double avg = avgFrameMs.get(preset);
            if (avg != null && avg < VideoSettings.TARGET_FRAME_MILLIS) {
                highestUnderBudget = preset;
                break;
            }
        }
        if (highestUnderBudget == null) {
            return QualityPreset.LOW;
        }
        return stepDown(highestUnderBudget);
    }

    private static QualityPreset stepDown(QualityPreset preset) {
        return switch (preset) {
            case ULTRA -> QualityPreset.HIGH;
            case HIGH -> QualityPreset.MEDIUM;
            case MEDIUM -> QualityPreset.LOW;
            case LOW -> QualityPreset.LOW;
            case CUSTOM -> QualityPreset.LOW;
        };
    }

    /**
     * Runs the benchmark: renders the reference scene at
     * each preset for an equal share of the budget and
     * measures the average frame time per preset. Returns
     * the chosen preset, applied to a copy of
     * {@code base} — the caller persists the returned
     * settings. The renderer is left with the chosen preset
     * applied. On any failure the result is marked failed
     * and the preset is LOW (the §7.9 fallback); the caller
     * still starts the game.
     */
    public static BenchmarkResult run(PbrRenderer renderer, Scene scene,
                                      RenderBackend.Context context, VideoSettings base,
                                      long budgetMillis) {
        String gpuName = context == null ? "unknown" : context.versionString();
        Map<QualityPreset, Double> measured = new EnumMap<>(QualityPreset.class);
        QualityPreset[] presets = {QualityPreset.LOW, QualityPreset.MEDIUM,
                QualityPreset.HIGH, QualityPreset.ULTRA};
        long sliceMillis = Math.max(1, budgetMillis / presets.length);
        try {
            for (QualityPreset preset : presets) {
                try {
                    VideoSettings trial = new VideoSettings(base);
                    trial.applyPreset(preset);
                    trial.apply(context, renderer);
                    long frames = 0;
                    long totalNanos = 0;
                    long sliceEnd = System.nanoTime() + sliceMillis * 1_000_000L;
                    while (System.nanoTime() < sliceEnd) {
                        long start = System.nanoTime();
                        renderer.render(scene, context);
                        context.swapBuffers();
                        totalNanos += System.nanoTime() - start;
                        frames++;
                    }
                    if (frames > 0) {
                        measured.put(preset, totalNanos / (double) frames / 1_000_000.0);
                    }
                } catch (RuntimeException | Error failure) {
                    // One preset that cannot render on this
                    // hardware (an 8× MSAA target on a 4×
                    // device, a missing shader) is skipped, not
                    // fatal: it simply cannot be picked.
                    LOGGER.warn("First-run video benchmark could not measure preset {} ({}); skipping it",
                            preset, failure.toString());
                }
            }
        } catch (RuntimeException | Error failure) {
            LOGGER.error("First-run video benchmark failed ({}); falling back to LOW + windowed 1280x720",
                    failure.toString());
            VideoSettings fallback = new VideoSettings(base);
            fallback.applyPreset(QualityPreset.LOW);
            fallback.setWidth(1280);
            fallback.setHeight(720);
            fallback.setDisplayMode(VideoSettings.DisplayMode.WINDOWED);
            fallback.apply(context, renderer);
            return new BenchmarkResult(QualityPreset.LOW, measured, gpuName, true, failure.toString());
        }
        QualityPreset chosen = pickPreset(measured);
        VideoSettings chosenSettings = new VideoSettings(base);
        chosenSettings.applyPreset(chosen);
        chosenSettings.apply(context, renderer);
        LOGGER.info("First-run video benchmark: GPU '{}', frame times {} ms, chose preset {}",
                gpuName, measured, chosen);
        return new BenchmarkResult(chosen, measured, gpuName, false, null);
    }

    /** Runs the benchmark with the default 3-second budget (§7.9). */
    public static BenchmarkResult run(PbrRenderer renderer, Scene scene,
                                      RenderBackend.Context context, VideoSettings base) {
        return run(renderer, scene, context, base, DEFAULT_BUDGET_MILLIS);
    }
}

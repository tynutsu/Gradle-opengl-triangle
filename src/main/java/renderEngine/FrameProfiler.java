package renderEngine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal frame-time instrumentation (Chapter 17 §17.2a). The
 * renderer records how long each frame took and how long each
 * named system took within it; this class keeps the last
 * second's worth of samples (at 60 fps, about 60 frames) and
 * reports the average, so a single slow frame does not skew
 * the numbers and a sustained slowdown is visible.
 *
 * <p>Deliberately minimal: no CI gating, no flame graphs, no
 * GPU timers — those arrive with the profiler UI (Issue 17).
 * This is the hook that UI will read: {@link #snapshot()} is
 * the frame-time graph's data, one entry per recent frame, and
 * {@link #averageTimings()} is the per-system table. Timing is
 * in milliseconds, measured with {@link System#nanoTime()}.</p>
 *
 * <p>Not thread-safe: the renderer calls it from the render
 * thread only.</p>
 */
public final class FrameProfiler {

    /** One frame's timings: the total, and each named system within it. */
    public record FrameSample(double frameMs, Map<String, Double> systemsMs) {
        public FrameSample {
            systemsMs = Map.copyOf(systemsMs);
        }
    }

    /** The rolling average over the samples kept: the mean frame time and the mean per system. */
    public record Averages(double frameMs, Map<String, Double> systemsMs) {
    }

    /** How many frames of history to keep: one second at 60 fps. */
    public static final int MAX_SAMPLES = 60;

    private final List<FrameSample> samples = new ArrayList<>();
    private final Map<String, Long> running = new LinkedHashMap<>();
    private final Map<String, Double> finished = new LinkedHashMap<>();
    private long frameStartNanos;

    /** Starts timing a frame. Call once per frame, before any system runs. */
    public void beginFrame() {
        frameStartNanos = System.nanoTime();
        running.clear();
        finished.clear();
    }

    /** Starts timing a named system within the current frame (e.g. "opaque", "transparent"). */
    public void begin(String system) {
        running.put(system, System.nanoTime());
    }

    /** Stops timing a named system. The system must have been started with {@link #begin(String)}. */
    public void end(String system) {
        Long start = running.remove(system);
        if (start == null) {
            throw new IllegalStateException("FrameProfiler.end(\"" + system + "\") without begin");
        }
        finished.put(system, (System.nanoTime() - start) / 1_000_000.0);
    }

    /** Ends the frame and records the sample. */
    public void endFrame() {
        double frameMs = (System.nanoTime() - frameStartNanos) / 1_000_000.0;
        samples.add(new FrameSample(frameMs, Map.copyOf(finished)));
        if (samples.size() > MAX_SAMPLES) {
            samples.remove(0);
        }
        running.clear();
        finished.clear();
    }

    /** The recent frame samples, oldest first. A copy — mutating it does not affect the profiler. */
    public List<FrameSample> snapshot() {
        return List.copyOf(samples);
    }

    /** The number of samples currently kept. */
    public int sampleCount() {
        return samples.size();
    }

    /** The rolling average frame time and per-system timings over the samples kept. */
    public Averages averages() {
        if (samples.isEmpty()) {
            return new Averages(0, Map.of());
        }
        double frameSum = 0;
        Map<String, Double> systemSums = new LinkedHashMap<>();
        for (FrameSample sample : samples) {
            frameSum += sample.frameMs();
            for (Map.Entry<String, Double> entry : sample.systemsMs().entrySet()) {
                systemSums.merge(entry.getKey(), entry.getValue(), Double::sum);
            }
        }
        Map<String, Double> systemAverages = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : systemSums.entrySet()) {
            systemAverages.put(entry.getKey(), entry.getValue() / samples.size());
        }
        return new Averages(frameSum / samples.size(), systemAverages);
    }
}

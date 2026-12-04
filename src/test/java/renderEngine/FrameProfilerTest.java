package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the frame profiler — samples, rolling averages,
 * and the one-second history cap. No GL context; the profiler
 * only measures time.
 */
@Tag("unit")
class FrameProfilerTest {

    @Test
    void emptyProfilerAveragesZero() {
        FrameProfiler profiler = new FrameProfiler();
        assertEquals(0, profiler.sampleCount());
        FrameProfiler.Averages averages = profiler.averages();
        assertEquals(0.0, averages.frameMs(), 1e-9);
        assertTrue(averages.systemsMs().isEmpty());
    }

    @Test
    void oneFrameRecordsOneSampleWithItsSystems() {
        FrameProfiler profiler = new FrameProfiler();
        profiler.beginFrame();
        profiler.begin("opaque");
        profiler.end("opaque");
        profiler.begin("transparent");
        profiler.end("transparent");
        profiler.endFrame();

        assertEquals(1, profiler.sampleCount());
        FrameProfiler.FrameSample sample = profiler.snapshot().get(0);
        assertTrue(sample.frameMs() >= 0);
        assertTrue(sample.systemsMs().containsKey("opaque"));
        assertTrue(sample.systemsMs().containsKey("transparent"));
        assertTrue(sample.systemsMs().get("opaque") >= 0);
    }

    @Test
    void historyIsCappedAtOneSecondOfFrames() {
        FrameProfiler profiler = new FrameProfiler();
        for (int i = 0; i < FrameProfiler.MAX_SAMPLES + 10; i++) {
            profiler.beginFrame();
            profiler.endFrame();
        }
        assertEquals(FrameProfiler.MAX_SAMPLES, profiler.sampleCount());
        assertEquals(FrameProfiler.MAX_SAMPLES, profiler.snapshot().size());
    }

    @Test
    void endingASystemThatNeverBeganThrows() {
        FrameProfiler profiler = new FrameProfiler();
        profiler.beginFrame();
        assertThrows(IllegalStateException.class, () -> profiler.end("opaque"));
    }

    @Test
    void averagesCoverTheSamplesKept() {
        FrameProfiler profiler = new FrameProfiler();
        for (int i = 0; i < 5; i++) {
            profiler.beginFrame();
            profiler.begin("opaque");
            profiler.end("opaque");
            profiler.endFrame();
        }
        FrameProfiler.Averages averages = profiler.averages();
        assertTrue(averages.frameMs() >= 0);
        assertTrue(averages.systemsMs().containsKey("opaque"));
        assertTrue(averages.systemsMs().get("opaque") >= 0);
    }
}

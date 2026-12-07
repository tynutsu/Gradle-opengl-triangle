package video;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the FPS cap maths (Chapter 07 §7.5). The
 * sleep itself is not timed here — only the computation —
 * so the tests stay fast and deterministic.
 */
@Tag("unit")
public class FramePacerTest {

    @Test
    void targetFrameTimeIsOneOverTheCap() {
        assertEquals(1_000_000_000L / 60, new FramePacer(60).targetFrameNanos());
        assertEquals(1_000_000_000L / 144, new FramePacer(144).targetFrameNanos());
        assertEquals(0, new FramePacer(0).targetFrameNanos());
    }

    @Test
    void sleepLeavesTheSpinTail() {
        FramePacer pacer = new FramePacer(60);
        long target = pacer.targetFrameNanos();
        // A frame that took nothing: sleep everything but the 2 ms spin tail.
        assertEquals(target - FramePacer.SPIN_MILLIS * 1_000_000L, pacer.computeSleepNanos(0));
        // A frame 1 ms into the spin tail: no sleep at all.
        assertEquals(0, pacer.computeSleepNanos(target - 1_000_000L));
        // A frame already over target: no sleep at all.
        assertEquals(0, pacer.computeSleepNanos(target + 1_000_000L));
    }

    @Test
    void unlimitedCapNeverSleeps() {
        FramePacer pacer = new FramePacer(0);
        assertEquals(0, pacer.computeSleepNanos(0));
        assertEquals(0, pacer.computeSleepNanos(1_000_000_000L));
    }

    @Test
    void paceWithUnlimitedCapReturnsImmediately() {
        // Would hang the test if it slept: a smoke check that
        // pace() is a no-op without a cap.
        new FramePacer(0).pace(System.nanoTime());
    }

    @Test
    void suggestionFiresAfterThirtySlowFramesAndOnlyOnce() {
        FramePacer pacer = new FramePacer(60);
        long slow = pacer.targetFrameNanos() + 1_000_000L;
        for (int i = 0; i < 29; i++) {
            pacer.recordFrameTimeNanos(slow);
            assertFalse(pacer.pollPresetSuggestion());
        }
        pacer.recordFrameTimeNanos(slow);
        assertTrue(pacer.pollPresetSuggestion());
        assertFalse(pacer.pollPresetSuggestion());
    }

    @Test
    void aFastFrameResetsTheSlowStreak() {
        FramePacer pacer = new FramePacer(60);
        long slow = pacer.targetFrameNanos() + 1_000_000L;
        for (int i = 0; i < 29; i++) {
            pacer.recordFrameTimeNanos(slow);
        }
        pacer.recordFrameTimeNanos(1_000_000L);
        for (int i = 0; i < 29; i++) {
            pacer.recordFrameTimeNanos(slow);
            assertFalse(pacer.pollPresetSuggestion());
        }
        pacer.recordFrameTimeNanos(slow);
        assertTrue(pacer.pollPresetSuggestion());
    }

    @Test
    void changingTheCapResetsTheStreak() {
        FramePacer pacer = new FramePacer(60);
        long slow = pacer.targetFrameNanos() + 1_000_000L;
        for (int i = 0; i < 29; i++) {
            pacer.recordFrameTimeNanos(slow);
        }
        pacer.setFpsCap(30);
        pacer.recordFrameTimeNanos(slow);
        assertFalse(pacer.pollPresetSuggestion());
    }
}

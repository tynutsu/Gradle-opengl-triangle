package video;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The FPS cap (§7.5): a sleep + spin-wait at the end of the
 * frame, measured against the frame timer. VSync and the cap
 * are independent — VSync on + cap 60 on a 60 Hz monitor is
 * the default; VSync off + cap 60 is for lower latency without
 * tearing protection; cap 0 (unlimited) is allowed but the UI
 * warns "Unlimited — GPU will run hot, fans will be loud".
 *
 * <p>Sleep granularity: on Windows the sleep granularity is
 * ~15.6 ms by default without a timer-resolution request
 * ({@code timeBeginPeriod}); ~1 ms is only available after
 * such a request, which this engine does not make — it
 * affects the whole OS. The pacer therefore sleeps most of
 * the remaining time and spins the last
 * {@link #SPIN_MILLIS} ms, accepting about ±1 ms of cap
 * imprecision (logged once, §7.5).</p>
 *
 * <p>Performance advisor (§7.5): when the frame time exceeds
 * the cap for {@link #SLOW_FRAME_THRESHOLD} consecutive
 * frames, {@link #pollPresetSuggestion()} returns true once
 * per session — the caller shows the one-time toast
 * ("Performance is below target — try MEDIUM?"). The toast
 * appears at most once per session and never during a
 * cutscene or a boss fight; gating it to the pause menu and
 * the settings screen is the caller's job.</p>
 */
public final class FramePacer {

    private static final Logger LOGGER = LoggerFactory.getLogger(FramePacer.class);

    /** The spin-wait tail of each paced frame (§7.5): sleep covers the rest. */
    public static final long SPIN_MILLIS = 2;

    /** Consecutive over-target frames before the preset suggestion fires (§7.5). */
    public static final int SLOW_FRAME_THRESHOLD = 30;

    private static final AtomicBoolean GRANULARITY_LOGGED = new AtomicBoolean();

    private int fpsCap;
    private int consecutiveSlowFrames;
    private boolean suggestionGiven;

    /** Creates a pacer for the given cap (0 = unlimited). */
    public FramePacer(int fpsCap) {
        this.fpsCap = VideoSettings.clampFpsCap(fpsCap);
        if (GRANULARITY_LOGGED.compareAndSet(false, true)) {
            LOGGER.info("FPS cap uses sleep + spin-wait (spin {} ms); the OS sleep granularity is "
                    + "~15.6 ms on Windows without a timer-resolution request, "
                    + "so the cap is accurate to about +/-1 ms", SPIN_MILLIS);
        }
    }

    /** The FPS cap this pacer enforces (0 = unlimited). */
    public int fpsCap() {
        return fpsCap;
    }

    public void setFpsCap(int fpsCap) {
        this.fpsCap = VideoSettings.clampFpsCap(fpsCap);
        consecutiveSlowFrames = 0;
    }

    /** The target frame time in nanoseconds, or 0 when the cap is unlimited. */
    public long targetFrameNanos() {
        return fpsCap <= 0 ? 0 : 1_000_000_000L / fpsCap;
    }

    /**
     * How long to sleep for a frame that has already taken
     * {@code elapsedNanos}: the remaining time minus the
     * spin tail, never negative. Pure, so the cap maths is
     * unit-testable without sleeping.
     */
    public long computeSleepNanos(long elapsedNanos) {
        long target = targetFrameNanos();
        if (target <= 0) {
            return 0;
        }
        long remaining = target - elapsedNanos;
        if (remaining <= 0) {
            return 0;
        }
        return Math.max(0, remaining - SPIN_MILLIS * 1_000_000L);
    }

    /**
     * Blocks until the frame that started at
     * {@code frameStartNanos} has lasted the target frame
     * time: sleeps most of the remainder, then spins the
     * last {@link #SPIN_MILLIS} ms. A frame that already
     * ran over target returns immediately. An unlimited cap
     * never blocks. An interrupt restores the interrupt
     * flag and returns.
     */
    public void pace(long frameStartNanos) {
        long target = targetFrameNanos();
        if (target <= 0) {
            return;
        }
        long sleepNanos = computeSleepNanos(System.nanoTime() - frameStartNanos);
        if (sleepNanos > 0) {
            try {
                Thread.sleep(sleepNanos / 1_000_000L, (int) (sleepNanos % 1_000_000L));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        while (System.nanoTime() - frameStartNanos < target) {
            Thread.onSpinWait();
        }
    }

    /**
     * Records one frame's length for the performance
     * advisor (§7.5). A frame over the target increments
     * the slow streak; a frame on target resets it.
     */
    public void recordFrameTimeNanos(long frameNanos) {
        long target = targetFrameNanos();
        if (target <= 0) {
            consecutiveSlowFrames = 0;
            return;
        }
        if (frameNanos > target) {
            consecutiveSlowFrames++;
        } else {
            consecutiveSlowFrames = 0;
        }
    }

    /**
     * True once per session, when
     * {@link #SLOW_FRAME_THRESHOLD} consecutive frames ran
     * over the target. The caller shows the one-time
     * "try a lower preset" toast. Consuming the suggestion
     * clears it; it never fires twice.
     */
    public boolean pollPresetSuggestion() {
        if (!suggestionGiven && consecutiveSlowFrames >= SLOW_FRAME_THRESHOLD) {
            suggestionGiven = true;
            return true;
        }
        return false;
    }
}

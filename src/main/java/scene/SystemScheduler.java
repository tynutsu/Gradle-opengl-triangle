package scene;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Runs the systems in a fixed order, once per frame
 * (Chapter 02 §2.3.4). The order is data, not code: systems are
 * added with an {@code order} number (lower runs first; equal
 * orders run in the order they were added), so reordering systems
 * does not require editing five files.
 *
 * <p>{@code Main}'s loop is: read input → scheduler.update(scene,
 * dt) → render(scene). {@code dt} is clamped: if a frame takes
 * longer than 0.1 s (a hitch, a breakpoint, a window drag), it is
 * clamped to 0.1 s so physics and animation do not explode, and a
 * WARN is logged if hitches happen more than once per second.
 * Fixed-timestep logic is not in Phase 1 — it arrives with
 * Chapter 09 — and until then every system uses the clamped
 * variable {@code dt}.</p>
 */
public final class SystemScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(SystemScheduler.class);

    /** A frame longer than this is a hitch; dt is clamped to this value. */
    public static final float MAX_DELTA_TIME_SECONDS = 0.1f;

    private record Entry(System system, int order) {
    }

    private final List<Entry> systems = new ArrayList<>();
    private final Deque<Long> hitchTimesNanos = new ArrayDeque<>();

    /** Adds a system to run at the given order (lower runs first). */
    public void add(System system, int order) {
        if (system == null) {
            throw new IllegalArgumentException("system must not be null");
        }
        systems.add(new Entry(system, order));
        systems.sort((a, b) -> Integer.compare(a.order(), b.order()));
    }

    /** Runs every system over the scene for one frame, with dt clamped to {@link #MAX_DELTA_TIME_SECONDS}. */
    public void update(Scene scene, float deltaTime) {
        float clamped = deltaTime;
        if (deltaTime > MAX_DELTA_TIME_SECONDS) {
            clamped = MAX_DELTA_TIME_SECONDS;
            // Fully qualified: scene.System (this package) shadows java.lang.System here.
            long now = java.lang.System.nanoTime();
            hitchTimesNanos.addLast(now);
            while (!hitchTimesNanos.isEmpty()
                    && now - hitchTimesNanos.peekFirst() > 1_000_000_000L) {
                hitchTimesNanos.removeFirst();
            }
            if (hitchTimesNanos.size() > 1) {
                LOGGER.warn("Frame hitches more than once per second ({} in the last second); "
                        + "dt clamped to {} s", hitchTimesNanos.size(), MAX_DELTA_TIME_SECONDS);
            }
        }
        for (Entry entry : systems) {
            entry.system().update(scene, clamped);
        }
    }
}

package loader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Debug-only GPU resource tracker (Chapter 01 §1.2.5). Every VAO/VBO
 * creation ({@link Loader}) and every shader program creation
 * ({@code renderEngine.ShaderProgram}) registers its id here; every
 * deletion unregisters it. At shutdown, any id still registered is
 * logged as a {@code WARN} leaked GPU resource; a clean exit logs
 * zero leaks. This is pure Java — no GL calls — so it is unit-testable
 * headless, and it is the seed of the asset/GPU-resource accounting
 * used in Phases 2 and 11.
 *
 * <p>A run killed mid-loop is out of scope for the tracker: the OS
 * reclaims the context, and that is documented in
 * {@code docs/lifecycle.md}, not silently claimed as clean.</p>
 */
public final class GpuResourceTracker {

    private static final Logger LOGGER = LoggerFactory.getLogger(GpuResourceTracker.class);

    // Keyed by kind + id: VAO, VBO and program ids live in separate GL
    // namespaces and can collide numerically, so a bare id is not a key.
    private static final Map<String, String> LIVE = new ConcurrentHashMap<>();

    private GpuResourceTracker() {
        // Static tracker only; never instantiated.
    }

    /** Registers a newly created GPU resource (VAO, VBO or shader program). */
    public static void register(String kind, int id) {
        LIVE.put(kind + "#" + id, kind + " " + id);
    }

    /** Unregisters a deleted GPU resource. */
    public static void unregister(String kind, int id) {
        LIVE.remove(kind + "#" + id);
    }

    /** How many GPU resources are still registered (i.e. not yet deleted). */
    public static int leakedCount() {
        return LIVE.size();
    }

    /**
     * Logs every still-registered resource as a {@code WARN}, or an
     * {@code INFO} line when nothing leaked. Call at shutdown, after
     * all cleanup has run.
     */
    public static void reportLeaks() {
        if (LIVE.isEmpty()) {
            LOGGER.info("GPU resource check: 0 leaked GPU resources");
            return;
        }
        LOGGER.warn("GPU resource check: {} leaked GPU resource(s)", LIVE.size());
        LIVE.values().forEach(resource ->
                LOGGER.warn("Leaked GPU resource: {}", resource));
    }

    /** Test-only: clears the registry without logging. */
    static void resetForTests() {
        LIVE.clear();
    }
}

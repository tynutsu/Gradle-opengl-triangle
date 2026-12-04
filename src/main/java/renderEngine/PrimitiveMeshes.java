package renderEngine;

import loader.Loader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The primitive meshes Phase 1 knows: one, {@code primitive:triangle}
 * (Chapter 02 §2.5). A mesh id is resolved to a {@link Model} once
 * and cached; the VAOs live in {@link Loader} and are deleted by
 * {@link Loader#cleanMemory()}.
 *
 * <p>An unknown mesh id is a WARN and the entity is skipped for
 * that frame — never a crash and never invisible in a way that hides
 * the mistake (the warning names the id). The Phase 2 rule — render
 * a magenta cube instead — arrives with the real mesh pipeline;
 * until then skipping with a warning is the honest behaviour.</p>
 */
public final class PrimitiveMeshes {

    private static final Logger LOGGER = LoggerFactory.getLogger(PrimitiveMeshes.class);

    /** The one primitive mesh id Phase 1 understands. */
    public static final String TRIANGLE = "primitive:triangle";

    /** The triangle Main used to build inline, now the one source of truth for it. */
    private static final float[] TRIANGLE_POSITIONS = {
            -0.66f, -0.66f, +0.0f,
            +0.66f, -0.66f, +0.0f,
            +0.00f, +0.66f, +0.0f
    };

    private static final Map<String, Model> CACHE = new HashMap<>();
    private static final Set<String> WARNED_UNKNOWN_IDS = new HashSet<>();

    private PrimitiveMeshes() {
        // Static cache only; never instantiated.
    }

    /** A copy of the triangle's vertex positions (3 vertices, NDC). */
    public static float[] trianglePositions() {
        return TRIANGLE_POSITIONS.clone();
    }

    /**
     * The model for a mesh id, creating it on first use. Returns null
     * for an unknown id (with a WARN, once per id). Must be called
     * after the GL context exists.
     */
    public static Model modelFor(String meshAssetId) {
        if (TRIANGLE.equals(meshAssetId)) {
            return CACHE.computeIfAbsent(TRIANGLE, id -> Loader.createModel(TRIANGLE_POSITIONS));
        }
        if (WARNED_UNKNOWN_IDS.add(meshAssetId)) {
            LOGGER.warn("Unknown mesh '{}': only {} exists until Phase 2; the entity will not be drawn",
                    meshAssetId, TRIANGLE);
        }
        return null;
    }

    /**
     * Drops the cache. Call after {@link Loader#cleanMemory()} has
     * deleted the VAOs — the cached models would otherwise point at
     * deleted VAOs. {@link applicationMain.Main} calls this on
     * shutdown; tests that clean up mid-suite must call it too.
     */
    public static void clear() {
        CACHE.clear();
        WARNED_UNKNOWN_IDS.clear();
    }
}

package renderEngine;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import core.render.RenderBackend;

/**
 * Resolves mesh ids to GPU meshes (Chapter 03 §3.3.1). The
 * built-in primitives are {@code primitive:triangle},
 * {@code primitive:quad}, {@code primitive:cube},
 * {@code primitive:plane}, {@code primitive:sphere} and
 * {@code primitive:cylinder} — no other mesh id is understood
 * until the mesh importer arrives (Issue 22). Each mesh is
 * uploaded once and the backend handle cached; the GPU objects
 * live in the backend and are deleted by {@link #clear()}.
 *
 * <p>An unknown mesh id is a load-time WARN (once per id) and the
 * entity renders as a <b>magenta cube</b> — never skipped, never
 * a crash. A missing mesh is an authoring mistake, and a magenta
 * cube in the middle of the scene is impossible to miss; a
 * silently skipped entity is not (Chapter 03 §3.3.1). The WARN
 * names the id and the entity, so the fix is obvious.</p>
 *
 * <p>This replaces Phase 1's {@code PrimitiveMeshes}, which
 * skipped unknown meshes. {@code PrimitiveMeshes} is kept for
 * the legacy triangle renderer only and is deleted with it
 * (Issue 09).</p>
 */
public final class MeshCache {

    private static final Logger LOG = LoggerFactory.getLogger(MeshCache.class);

    /** The prefix every built-in primitive mesh id starts with. */
    public static final String PRIMITIVE_PREFIX = "primitive:";

    /** The built-in primitive mesh ids, in the order the plan lists them. */
    public static final Set<String> PRIMITIVE_IDS = Set.of(
            "primitive:triangle", "primitive:quad", "primitive:cube",
            "primitive:plane", "primitive:sphere", "primitive:cylinder");

    private final RenderBackend backend;
    private final Map<String, Integer> handles = new HashMap<>();
    private final Map<String, Mesh> meshes = new HashMap<>();
    private final Set<String> warnedUnknownIds = new HashSet<>();

    /** Creates a cache for the given backend. Must be created after the GL context exists. */
    public MeshCache(RenderBackend backend) {
        this.backend = backend;
    }

    /**
     * The backend handle for a mesh id, uploading it on first
     * use. For an unknown id, logs a WARN once per id and returns
     * the magenta-cube handle instead.
     */
    public int handleFor(String meshAssetId, String entityName) {
        Mesh resolved = resolveMesh(meshAssetId, entityName);
        return handles.computeIfAbsent(meshAssetId, id -> backend.createMesh(resolved.data()));
    }

    /** The CPU mesh used by the renderer for bounds and draw submission. */
    public Mesh resolveMesh(String meshAssetId, String entityName) {
        Mesh mesh = meshes.computeIfAbsent(meshAssetId, MeshCache::meshFor);
        if (mesh == null) {
            if (warnedUnknownIds.add(meshAssetId)) {
                LOG.warn("Unknown mesh '{}' on entity '{}': rendering a magenta cube instead "
                        + "(known meshes: {})", meshAssetId, entityName, PRIMITIVE_IDS);
            }
            mesh = Mesh.cube();
            meshes.put(meshAssetId, mesh);
        }
        return mesh;
    }

    /**
     * The built-in mesh for an id, or null for an unknown id.
     * Used by tests and by the load-time validation in Main,
     * which reports every unknown mesh before the first frame.
     */
    public static Mesh meshFor(String meshAssetId) {
        return switch (meshAssetId) {
            case "primitive:triangle" -> Mesh.triangle();
            case "primitive:quad" -> Mesh.quad();
            case "primitive:cube" -> Mesh.cube();
            case "primitive:plane" -> Mesh.plane();
            case "primitive:sphere" -> Mesh.sphere();
            case "primitive:cylinder" -> Mesh.cylinder();
            default -> null;
        };
    }

    /** True when the id names a built-in primitive mesh. */
    public static boolean isKnown(String meshAssetId) {
        return PRIMITIVE_IDS.contains(meshAssetId);
    }

    /** Deletes every uploaded mesh and drops the cache. Call on shutdown; the handles are invalid afterwards. */
    public void clear() {
        for (int handle : handles.values()) {
            backend.deleteMesh(handle);
        }
        handles.clear();
        meshes.clear();
        warnedUnknownIds.clear();
    }
}

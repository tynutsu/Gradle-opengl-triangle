package scene;

import java.util.Objects;

/**
 * Draws a mesh on the entity (Chapter 02 §2.3.2). The mesh and the
 * material are asset ids (strings), never GPU objects — a component
 * that needs a GPU resource holds the id, and the renderer resolves
 * it.
 *
 * <p>Phase 1 knows one mesh id, {@code primitive:triangle}; other
 * primitives and real meshes arrive with Phase 2, which also adds
 * the missing-mesh rule (a mesh id that does not exist is a load-time
 * WARN and the entity renders as a magenta cube, never a crash).
 * Until then an unknown mesh id is a WARN and the entity is skipped
 * for that frame.</p>
 */
public final class MeshRenderer implements Component {

    /** The mesh to draw, e.g. {@code primitive:triangle}. */
    private final String meshAssetId;

    /** The material to draw it with, e.g. {@code material:white}. */
    private final String materialAssetId;

    /** False hides the entity without removing it from the scene. */
    private final boolean visible;

    /** Draw layer; rendering order by layer arrives with Phase 2. */
    private final int layer;

    /** A visible mesh on layer 0 with the default white material. */
    public MeshRenderer(String meshAssetId) {
        this(meshAssetId, "material:white", true, 0);
    }

    public MeshRenderer(String meshAssetId, String materialAssetId, boolean visible, int layer) {
        this.meshAssetId = Objects.requireNonNull(meshAssetId, "meshAssetId");
        this.materialAssetId = Objects.requireNonNull(materialAssetId, "materialAssetId");
        this.visible = visible;
        this.layer = layer;
    }

    public String meshAssetId() {
        return meshAssetId;
    }

    public String materialAssetId() {
        return materialAssetId;
    }

    public boolean visible() {
        return visible;
    }

    public int layer() {
        return layer;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MeshRenderer renderer
                && meshAssetId.equals(renderer.meshAssetId)
                && materialAssetId.equals(renderer.materialAssetId)
                && visible == renderer.visible
                && layer == renderer.layer;
    }

    @Override
    public int hashCode() {
        return Objects.hash(meshAssetId, materialAssetId, visible, layer);
    }

    @Override
    public String toString() {
        return "MeshRenderer{mesh=" + meshAssetId + ", material=" + materialAssetId
                + ", visible=" + visible + ", layer=" + layer + "}";
    }
}

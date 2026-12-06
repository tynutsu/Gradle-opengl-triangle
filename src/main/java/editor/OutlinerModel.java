package editor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import renderEngine.MeshCache;
import scene.Entity;
import scene.Light;
import scene.MeshRenderer;
import scene.Parent;
import scene.Scene;
import scene.Camera;

/**
 * The outliner (Chapter 04 §4.4): the scene's entities as a
 * tree, alphabetical by default, with a search box that filters
 * as you type, and drag-to-reparent in the outliner. Pure logic
 * over the scene - no GL, no widgets - so the tree, the search
 * and the cycle check are all unit-testable.
 *
 * <p>Reparenting uses the same cycle check as the scene loader:
 * a reparent that would create a cycle is refused with a
 * status-bar message, not a crash (Chapter 04 §4.4).
 */
public final class OutlinerModel {

    /** What kind of entity a row is, for the type icon. */
    public enum EntityType {
        MESH, LIGHT, CAMERA, EMPTY
    }

    /** One row of the outliner tree. */
    public record Row(Entity entity, int depth, String name, EntityType type,
                      boolean visible, boolean warning) {
    }

    /** The result of a reparent attempt: whether it happened, and the message for the status bar. */
    public record ReparentResult(boolean ok, String message) {
    }

    private OutlinerModel() {
    }

    /**
     * The rows to show for the given search query. Entities are
     * sorted alphabetically; children sit under their parent.
     * A blank query shows everything. A non-blank query matches
     * name substrings case-insensitively, and keeps the matching
     * entities' ancestors (so the tree still makes sense) and
     * descendants (they live under a match).
     */
    public static List<Row> rows(Scene scene, String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        Set<Entity> shown = new HashSet<>();
        if (needle.isEmpty()) {
            shown.addAll(scene.entities());
        } else {
            for (Entity entity : scene.entities()) {
                if (scene.nameOf(entity).toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                    shown.add(entity);
                    addAncestors(scene, entity, shown);
                    addDescendants(scene, entity, shown);
                }
            }
        }
        List<Row> rows = new ArrayList<>();
        List<Entity> roots = roots(scene);
        roots.sort(Comparator.comparing(scene::nameOf, String.CASE_INSENSITIVE_ORDER));
        for (Entity root : roots) {
            addRows(scene, root, 0, shown, rows);
        }
        return rows;
    }

    /**
     * Reparents {@code entity} under {@code newParent} (or to the
     * root when {@code newParent} is null). Refuses - with a
     * message, not a crash - a reparent onto the entity itself
     * or onto one of its descendants, which would create a cycle.
     * Reparenting to the entity's current parent is a no-op that
     * still reports success.
     */
    public static ReparentResult reparent(Scene scene, Entity entity, Entity newParent) {
        if (entity == null) {
            return new ReparentResult(false, "No entity to reparent");
        }
        if (newParent != null && newParent.equals(entity)) {
            return new ReparentResult(false,
                    "Cannot parent '" + scene.nameOf(entity) + "' to itself");
        }
        if (newParent != null && isDescendantOf(scene, newParent, entity)) {
            return new ReparentResult(false,
                    "Cannot parent '" + scene.nameOf(entity) + "' under its own descendant '"
                            + scene.nameOf(newParent) + "': that would create a cycle");
        }
        Parent current = scene.getComponent(entity, Parent.class);
        long currentParentId = current == null ? -1 : current.parentEntityId();
        long newParentId = newParent == null ? -1 : newParent.id;
        if (currentParentId == newParentId) {
            return new ReparentResult(true, "'" + scene.nameOf(entity) + "' is already there");
        }
        if (newParent == null) {
            scene.removeComponent(entity, Parent.class);
        } else {
            scene.addComponent(entity, new Parent(newParent.id));
        }
        String where = newParent == null ? "the scene root"
                : "'" + scene.nameOf(newParent) + "'";
        return new ReparentResult(true,
                "'" + scene.nameOf(entity) + "' is now under " + where);
    }

    /** The entity type, for the row's icon: mesh, light, camera, or empty. */
    public static EntityType typeOf(Scene scene, Entity entity) {
        if (scene.hasComponent(entity, MeshRenderer.class)) {
            return EntityType.MESH;
        }
        if (scene.hasComponent(entity, Light.class)) {
            return EntityType.LIGHT;
        }
        if (scene.hasComponent(entity, Camera.class)) {
            return EntityType.CAMERA;
        }
        return EntityType.EMPTY;
    }

    /**
     * True when the row should carry a warning dot: a missing
     * mesh (the id names no built-in primitive) or a dangling
     * parent (the parent entity does not exist). A loaded scene
     * cannot have a dangling parent - the loader rejects it —
     * but a reparent that races a delete still has to be visible.
     */
    public static boolean hasWarning(Scene scene, Entity entity) {
        MeshRenderer mesh = scene.getComponent(entity, MeshRenderer.class);
        if (mesh != null && !MeshCache.isKnown(mesh.meshAssetId())) {
            return true;
        }
        Parent parent = scene.getComponent(entity, Parent.class);
        return parent != null && scene.getEntity(parent.parentEntityId()) == null;
    }

    /** Whether the entity is visible in the viewport (a hidden entity still lists). */
    public static boolean isVisible(Scene scene, Entity entity) {
        MeshRenderer mesh = scene.getComponent(entity, MeshRenderer.class);
        return mesh == null || mesh.visible();
    }

    private static List<Entity> roots(Scene scene) {
        List<Entity> roots = new ArrayList<>();
        for (Entity entity : scene.entities()) {
            Parent parent = scene.getComponent(entity, Parent.class);
            if (parent == null || scene.getEntity(parent.parentEntityId()) == null) {
                roots.add(entity);
            }
        }
        return roots;
    }

    private static void addRows(Scene scene, Entity entity, int depth,
                                Set<Entity> shown, List<Row> rows) {
        if (!shown.contains(entity)) {
            return;
        }
        rows.add(new Row(entity, depth, scene.nameOf(entity), typeOf(scene, entity),
                isVisible(scene, entity), hasWarning(scene, entity)));
        List<Entity> children = scene.childrenOf(entity);
        children.sort(Comparator.comparing(scene::nameOf, String.CASE_INSENSITIVE_ORDER));
        for (Entity child : children) {
            addRows(scene, child, depth + 1, shown, rows);
        }
    }

    private static void addAncestors(Scene scene, Entity entity, Set<Entity> shown) {
        Parent parent = scene.getComponent(entity, Parent.class);
        while (parent != null) {
            Entity parentEntity = scene.getEntity(parent.parentEntityId());
            if (parentEntity == null || !shown.add(parentEntity)) {
                return;
            }
            parent = scene.getComponent(parentEntity, Parent.class);
        }
    }

    private static void addDescendants(Scene scene, Entity entity, Set<Entity> shown) {
        for (Entity child : scene.childrenOf(entity)) {
            if (shown.add(child)) {
                addDescendants(scene, child, shown);
            }
        }
    }

    /** True when {@code candidate} is {@code ancestor} or sits under it. */
    private static boolean isDescendantOf(Scene scene, Entity candidate, Entity ancestor) {
        Entity current = candidate;
        while (current != null) {
            if (current.equals(ancestor)) {
                return true;
            }
            Parent parent = scene.getComponent(current, Parent.class);
            current = parent == null ? null : scene.getEntity(parent.parentEntityId());
        }
        return false;
    }
}

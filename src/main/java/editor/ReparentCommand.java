package editor;

import scene.Entity;
import scene.Parent;
import scene.Scene;

/**
 * A reparent from the outliner (Chapter 04 §4.4): dragging an
 * entity onto another row, or out of the outliner to the root.
 * The cycle check lives in {@link OutlinerModel} and is reused
 * here, so a command that would create a cycle fails before it
 * mutates anything — never a crash, a status message instead.
 * A reparent to the entity's current parent is a no-op that
 * still reports success, exactly as the outliner does.
 */
public final class ReparentCommand implements EditorCommand {

    private final Scene scene;
    private final Entity entity;
    private final Entity newParent;
    private final long beforeParentId;
    private final String label;

    /**
     * @param newParent the new parent, or null for the scene root.
     */
    public ReparentCommand(Scene scene, Entity entity, Entity newParent) {
        if (scene == null || entity == null) {
            throw new IllegalArgumentException("A reparent command needs a scene and an entity");
        }
        if (scene.getEntity(entity.id) == null) {
            throw new IllegalArgumentException("Cannot reparent an entity that is not in the scene");
        }
        this.scene = scene;
        this.entity = entity;
        this.newParent = newParent;
        Parent current = scene.getComponent(entity, Parent.class);
        this.beforeParentId = current == null ? -1 : current.parentEntityId();
        this.label = "Reparent " + scene.nameOf(entity);
    }

    @Override
    public void execute() {
        apply(newParent);
    }

    @Override
    public void undo() {
        Entity before = beforeParentId < 0 ? null : scene.getEntity(beforeParentId);
        if (beforeParentId >= 0 && before == null) {
            throw new IllegalStateException("Cannot undo '" + label
                    + "': the previous parent no longer exists");
        }
        apply(before);
    }

    @Override
    public String label() {
        return label;
    }

    private void apply(Entity parent) {
        OutlinerModel.ReparentResult result = OutlinerModel.reparent(scene, entity, parent);
        if (!result.ok()) {
            throw new IllegalStateException(result.message());
        }
    }
}

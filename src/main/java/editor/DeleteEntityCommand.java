package editor;

import java.util.List;

import scene.Entity;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;

/**
 * Deleting an entity (Chapter 04 §4.5): stores the full
 * serialised entity JSON, so undo restores it exactly —
 * including its children, its components and any unknown data
 * the file carried. Deleting a parent deletes its subtree (the
 * scene's rule: a child whose parent no longer exists would be
 * a dangling parent), and the snapshot holds the whole subtree,
 * so undo brings all of it back.
 */
public final class DeleteEntityCommand implements EditorCommand {

    private final Scene scene;
    private final Entity entity;
    private final String snapshot;
    private final String name;
    private final SceneSerializer serializer;

    public DeleteEntityCommand(Scene scene, Entity entity) {
        this(scene, entity, new SceneSerializer());
    }

    DeleteEntityCommand(Scene scene, Entity entity, SceneSerializer serializer) {
        if (scene == null || entity == null) {
            throw new IllegalArgumentException("A delete command needs a scene and an entity");
        }
        if (scene.getEntity(entity.id) == null) {
            throw new IllegalArgumentException("Cannot delete an entity that is not in the scene");
        }
        this.scene = scene;
        this.entity = entity;
        this.name = scene.nameOf(entity);
        this.serializer = serializer;
        this.snapshot = serializer.entityToJson(scene, entity);
    }

    @Override
    public void execute() {
        if (scene.getEntity(entity.id) == null) {
            throw new IllegalStateException("Cannot delete '" + name + "': it is already gone");
        }
        scene.destroyEntity(entity);
    }

    @Override
    public void undo() {
        if (scene.getEntity(entity.id) != null) {
            throw new IllegalStateException("Cannot undo the delete of '" + name
                    + "': an entity with that id already exists");
        }
        try {
            List<Entity> restored = serializer.restoreEntities(scene, snapshot);
            if (restored.stream().noneMatch(restoredEntity -> restoredEntity.id == entity.id)) {
                throw new IllegalStateException("Cannot undo the delete of '" + name
                        + "': the snapshot did not contain it");
            }
        } catch (SceneLoadException e) {
            throw new IllegalStateException("Cannot undo the delete of '" + name + "': "
                    + e.getMessage(), e);
        }
    }

    @Override
    public String label() {
        return "Delete " + name;
    }
}

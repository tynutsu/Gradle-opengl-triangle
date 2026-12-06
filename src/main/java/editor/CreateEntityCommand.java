package editor;

import java.util.ArrayList;
import java.util.List;

import scene.Component;
import scene.Entity;
import scene.Parent;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;

/**
 * Creating an entity (Chapter 04 §4.5): the toolbar's Add
 * buttons, a drag from the content browser, a duplicate. The
 * first execute creates the entity and snapshots it; undo
 * destroys it; redo restores the snapshot, so the entity comes
 * back with its original id — a reparent or a child that pointed
 * at it still points at the same entity.
 */
public final class CreateEntityCommand implements EditorCommand {

    private final Scene scene;
    private final String name;
    private final long parentId;
    private final List<Component> components;
    private final SceneSerializer serializer;
    private String snapshot;
    private Long createdId;

    public CreateEntityCommand(Scene scene, String name, long parentId,
                               List<Component> components) {
        this(scene, name, parentId, components, new SceneSerializer());
    }

    CreateEntityCommand(Scene scene, String name, long parentId,
                        List<Component> components, SceneSerializer serializer) {
        if (scene == null || name == null || name.isBlank() || components == null) {
            throw new IllegalArgumentException("A create command needs a scene, a name and components");
        }
        this.scene = scene;
        this.name = name;
        this.parentId = parentId;
        this.components = new ArrayList<>();
        for (Component component : components) {
            this.components.add(ComponentCopy.copy(component));
        }
        this.serializer = serializer;
    }

    @Override
    public void execute() {
        if (snapshot == null) {
            Entity entity = scene.createEntity(uniqueName(scene, name));
            for (Component component : components) {
                scene.addComponent(entity, ComponentCopy.copy(component));
            }
            if (parentId >= 0) {
                if (scene.getEntity(parentId) == null) {
                    throw new IllegalStateException("Cannot create '" + name
                            + "': the parent entity " + parentId + " does not exist");
                }
                scene.addComponent(entity, new Parent(parentId));
            }
            createdId = entity.id;
            snapshot = serializer.entityToJson(scene, entity);
        } else {
            try {
                List<Entity> restored = serializer.restoreEntities(scene, snapshot);
                if (restored.stream().noneMatch(entity -> entity.id == createdId)) {
                    throw new IllegalStateException("Cannot redo '" + label()
                            + "': the snapshot did not contain the created entity");
                }
            } catch (SceneLoadException e) {
                throw new IllegalStateException("Cannot redo '" + label() + "': " + e.getMessage(), e);
            }
        }
    }

    @Override
    public void undo() {
        if (createdId == null || scene.getEntity(createdId) == null) {
            throw new IllegalStateException("Cannot undo '" + label() + "': the entity is already gone");
        }
        scene.destroyEntity(scene.getEntity(createdId));
    }

    @Override
    public String label() {
        return "Create " + name;
    }

    /** The created entity, or null before the first execute. */
    public Entity createdEntity() {
        return createdId == null ? null : scene.getEntity(createdId);
    }

    private static String uniqueName(Scene scene, String base) {
        String candidate = base;
        int suffix = 2;
        while (true) {
            boolean taken = false;
            for (Entity entity : scene.entities()) {
                if (scene.nameOf(entity).equals(candidate)) {
                    taken = true;
                    break;
                }
            }
            if (!taken) {
                return candidate;
            }
            candidate = base + " (" + suffix++ + ")";
        }
    }
}

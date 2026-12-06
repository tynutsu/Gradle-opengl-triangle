package editor;

import scene.Component;
import scene.Entity;
import scene.Name;
import scene.Scene;

/**
 * Removing a component from the details panel (Chapter 04
 * §4.4). The removed component is stored, so undo puts exactly
 * it back. A name cannot be removed — an entity always has one.
 * Components that hold data (a light, a mesh renderer) ask for
 * confirmation in the panel before this command is made; the
 * command itself only does the removal.
 */
public final class RemoveComponentCommand implements EditorCommand {

    private final Scene scene;
    private final Entity entity;
    private final Class<? extends Component> type;
    private final Component removed;
    private final String label;

    public RemoveComponentCommand(Scene scene, Entity entity, Class<? extends Component> type) {
        if (scene == null || entity == null || type == null) {
            throw new IllegalArgumentException("A remove-component command needs a scene, "
                    + "an entity and a component type");
        }
        if (type == Name.class) {
            throw new IllegalArgumentException("A Name cannot be removed: an entity always has one");
        }
        if (scene.getEntity(entity.id) == null) {
            throw new IllegalArgumentException("Cannot remove a component from an entity not in the scene");
        }
        Component current = scene.getComponent(entity, type);
        if (current == null) {
            throw new IllegalArgumentException("Entity '" + scene.nameOf(entity)
                    + "' has no " + type.getSimpleName() + " to remove");
        }
        this.scene = scene;
        this.entity = entity;
        this.type = type;
        this.removed = ComponentCopy.copy(current);
        this.label = "Remove " + type.getSimpleName() + " from " + scene.nameOf(entity);
    }

    @Override
    public void execute() {
        if (!scene.hasComponent(entity, type)) {
            throw new IllegalStateException("Cannot apply '" + label
                    + "': the component is already gone");
        }
        scene.removeComponent(entity, type);
    }

    @Override
    public void undo() {
        scene.addComponent(entity, ComponentCopy.copy(removed));
    }

    @Override
    public String label() {
        return label;
    }
}

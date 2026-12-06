package editor;

import scene.Component;
import scene.Entity;
import scene.Name;
import scene.Scene;

/**
 * Adding a component from the details panel (Chapter 04 §4.4):
 * the dropdown of registered component types, with the
 * component's default values. Undo removes it again. A name is
 * not a component that can be added — every entity already has
 * one, and renaming goes through
 * {@link SetPropertyCommand}.
 */
public final class AddComponentCommand implements EditorCommand {

    private final Scene scene;
    private final Entity entity;
    private final Component component;
    private final String label;

    public AddComponentCommand(Scene scene, Entity entity, Component component) {
        if (scene == null || entity == null || component == null) {
            throw new IllegalArgumentException("An add-component command needs a scene, "
                    + "an entity and a component");
        }
        if (component instanceof Name) {
            throw new IllegalArgumentException("A Name cannot be added: every entity already has one");
        }
        if (scene.getEntity(entity.id) == null) {
            throw new IllegalArgumentException("Cannot add a component to an entity not in the scene");
        }
        this.scene = scene;
        this.entity = entity;
        this.component = ComponentCopy.copy(component);
        this.label = "Add " + component.getClass().getSimpleName()
                + " to " + scene.nameOf(entity);
    }

    @Override
    public void execute() {
        if (scene.hasComponent(entity, component.getClass())) {
            throw new IllegalStateException("Cannot apply '" + label
                    + "': the entity already has that component");
        }
        scene.addComponent(entity, ComponentCopy.copy(component));
    }

    @Override
    public void undo() {
        scene.removeComponent(entity, component.getClass());
    }

    @Override
    public String label() {
        return label;
    }
}

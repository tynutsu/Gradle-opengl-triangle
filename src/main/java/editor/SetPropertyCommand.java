package editor;

import scene.Component;
import scene.Entity;
import scene.Scene;

/**
 * One field change on one component (Chapter 04 §4.5): the
 * details panel's edits, the visibility eye, and any other
 * single-component change. The before and after values are
 * whole components (a transform, a mesh renderer, a light…),
 * copied at construction, so undo restores exactly what was
 * there — including a rename, which {@link Scene} treats as
 * adding a {@code Name} component.
 */
public final class SetPropertyCommand implements EditorCommand {

    private final Scene scene;
    private final Entity entity;
    private final Class<? extends Component> type;
    private final Component before;
    private final Component after;
    private final String label;

    public SetPropertyCommand(Scene scene, Entity entity, Class<? extends Component> type,
                              Component before, Component after, String label) {
        if (scene == null || entity == null || type == null || before == null || after == null) {
            throw new IllegalArgumentException("A property command needs a scene, entity, type, "
                    + "before and after value");
        }
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("A command needs a label for the Edit menu");
        }
        this.scene = scene;
        this.entity = entity;
        this.type = type;
        this.before = ComponentCopy.copy(before);
        this.after = ComponentCopy.copy(after);
        this.label = label;
    }

    @Override
    public void execute() {
        requireCurrent(before, "apply");
        scene.addComponent(entity, ComponentCopy.copy(after));
    }

    @Override
    public void undo() {
        requireCurrent(after, "undo");
        scene.addComponent(entity, ComponentCopy.copy(before));
    }

    @Override
    public String label() {
        return label;
    }

    private void requireCurrent(Component expected, String what) {
        if (scene.getEntity(entity.id) == null) {
            throw new IllegalStateException("Cannot " + what + " '" + label + "': the entity no longer exists");
        }
        Component current = scene.getComponent(entity, type);
        if (current == null || !current.equals(expected)) {
            throw new IllegalStateException("Cannot " + what + " '" + label
                    + "': the component changed since the command was made");
        }
    }
}

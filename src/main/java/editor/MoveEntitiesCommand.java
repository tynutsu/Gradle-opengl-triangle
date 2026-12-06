package editor;

import java.util.LinkedHashMap;
import java.util.Map;

import scene.Entity;
import scene.Scene;
import scene.Transform;

/**
 * A move of one or more entities (Chapter 04 §4.5): a gizmo
 * drag is one command, not one per frame of the drag, and a
 * multi-select move is one command for all of them — the drag
 * accumulates deltas and commits on mouse release. Before and
 * after are whole transforms, copied at construction, so undo
 * restores positions, rotations and scales exactly.
 */
public final class MoveEntitiesCommand implements EditorCommand {

    private final Scene scene;
    private final Map<Entity, Transform> before;
    private final Map<Entity, Transform> after;
    private final String label;

    public MoveEntitiesCommand(Scene scene, Map<Entity, Transform> before,
                               Map<Entity, Transform> after, String label) {
        if (scene == null || before == null || after == null || before.isEmpty()
                || !before.keySet().equals(after.keySet())) {
            throw new IllegalArgumentException("A move command needs the same non-empty set of "
                    + "entities before and after");
        }
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("A command needs a label for the Edit menu");
        }
        this.scene = scene;
        this.before = copyAll(before);
        this.after = copyAll(after);
        this.label = label;
    }

    @Override
    public void execute() {
        requireCurrent(before, "apply");
        apply(after);
    }

    @Override
    public void undo() {
        requireCurrent(after, "undo");
        apply(before);
    }

    @Override
    public String label() {
        return label;
    }

    private void apply(Map<Entity, Transform> transforms) {
        for (Map.Entry<Entity, Transform> entry : transforms.entrySet()) {
            scene.addComponent(entry.getKey(), ComponentCopy.copyTransform(entry.getValue()));
        }
    }

    private void requireCurrent(Map<Entity, Transform> expected, String what) {
        for (Map.Entry<Entity, Transform> entry : expected.entrySet()) {
            if (scene.getEntity(entry.getKey().id) == null) {
                throw new IllegalStateException("Cannot " + what + " '" + label
                        + "': an entity no longer exists");
            }
            Transform current = scene.getComponent(entry.getKey(), Transform.class);
            if (current == null || !current.equals(entry.getValue())) {
                throw new IllegalStateException("Cannot " + what + " '" + label
                        + "': a transform changed since the command was made");
            }
        }
    }

    private static Map<Entity, Transform> copyAll(Map<Entity, Transform> transforms) {
        Map<Entity, Transform> copies = new LinkedHashMap<>();
        for (Map.Entry<Entity, Transform> entry : transforms.entrySet()) {
            copies.put(entry.getKey(), ComponentCopy.copyTransform(entry.getValue()));
        }
        return copies;
    }
}

package editor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import scene.Entity;
import scene.Scene;

/**
 * The editor's selection (Chapter 04 §4.3): the entities the
 * viewport and outliner agree are selected, in selection order.
 * Multi-select is Shift-click to add; Ctrl-A selects all; click
 * on empty space deselects. Pure state, no GL.
 */
public final class EditorSelection {

    private final Set<Entity> selected = new LinkedHashSet<>();

    /** Selects exactly this entity (or nothing, for null). */
    public void select(Entity entity) {
        selected.clear();
        if (entity != null) {
            selected.add(entity);
        }
    }

    /** Adds the entity to the selection, keeping the rest. */
    public void add(Entity entity) {
        if (entity != null) {
            selected.add(entity);
        }
    }

    /** Toggles the entity: adds it if absent, removes it if present. */
    public void toggle(Entity entity) {
        if (entity == null) {
            return;
        }
        if (!selected.remove(entity)) {
            selected.add(entity);
        }
    }

    /** Removes the entity from the selection, if present. */
    public void remove(Entity entity) {
        selected.remove(entity);
    }

    /** Clears the selection. */
    public void clear() {
        selected.clear();
    }

    /** Selects every entity in the scene. */
    public void selectAll(Scene scene) {
        selected.clear();
        selected.addAll(scene.entities());
    }

    /** True when the entity is selected. */
    public boolean contains(Entity entity) {
        return selected.contains(entity);
    }

    /** True when nothing is selected. */
    public boolean isEmpty() {
        return selected.isEmpty();
    }

    /** The number of selected entities. */
    public int size() {
        return selected.size();
    }

    /** The selected entities, in selection order. */
    public List<Entity> entities() {
        return new ArrayList<>(selected);
    }

    /** The single selected entity, or null when the selection is not exactly one. */
    public Entity single() {
        return selected.size() == 1 ? selected.iterator().next() : null;
    }
}

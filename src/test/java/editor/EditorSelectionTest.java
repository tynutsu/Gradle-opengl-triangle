package editor;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import scene.Entity;
import scene.Scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the editor selection — no GL. Fails if select,
 * add, toggle, clear or select-all leaves the wrong set.
 */
@Tag("unit")
public class EditorSelectionTest {

    @Test
    void selectAddToggleClear() {
        Scene scene = new Scene("Test");
        Entity a = scene.createEntity("A");
        Entity b = scene.createEntity("B");
        EditorSelection selection = new EditorSelection();

        assertTrue(selection.isEmpty());
        selection.select(a);
        assertEquals(1, selection.size());
        assertEquals(a, selection.single());

        selection.add(b);
        assertEquals(2, selection.size());
        assertNull(selection.single());

        selection.toggle(a);
        assertEquals(1, selection.size());
        assertTrue(selection.contains(b));
        selection.toggle(a);
        assertEquals(2, selection.size());

        selection.clear();
        assertTrue(selection.isEmpty());
    }

    @Test
    void selectAllSelectsEveryEntity() {
        Scene scene = new Scene("Test");
        scene.createEntity("A");
        scene.createEntity("B");
        scene.createEntity("C");
        EditorSelection selection = new EditorSelection();
        selection.selectAll(scene);
        assertEquals(3, selection.size());
        assertFalse(selection.isEmpty());
    }

    @Test
    void selectNullClears() {
        Scene scene = new Scene("Test");
        Entity a = scene.createEntity("A");
        EditorSelection selection = new EditorSelection();
        selection.select(a);
        selection.select(null);
        assertTrue(selection.isEmpty());
    }
}

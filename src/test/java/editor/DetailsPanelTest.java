package editor;

import java.nio.file.Path;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import scene.Entity;
import scene.MeshRenderer;
import scene.Scene;
import scene.SystemScheduler;
import scene.Transform;
import scene.Vec3;
import ui.minimal.UiContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration layer: the details panel (Chapter 04 §4.4), driven
 * through real frames — {@link EditorApp#handleInput} then
 * {@link EditorApp#buildUi} — at 1024x576, the visual test's
 * size. Fails if a scrub, a rename, a typed value or a
 * multi-select edit does not land, undo, or redo exactly.
 *
 * <p>Rects at 1024x576 (details panel 220 high, content
 * x=752 y=226 w=264 — the status bar moved the middle row up
 * 22px): Name field (812,226,196,24); Transform header y=250;
 * Position row y=274, X field (842,274,54,24); MeshRenderer
 * header y=346.
 */
@Tag("integration")
public class DetailsPanelTest {

    private static final int WIDTH = 1024;
    private static final int HEIGHT = 576;

    /** One editor, driven frame by frame without a window. */
    private static final class Harness {
        final UiContext ui = new UiContext();
        final EditorLayout layout = new EditorLayout();
        final EditorLayout.Regions regions = layout.regions(WIDTH, HEIGHT);
        final SystemScheduler scheduler = new SystemScheduler();
        final EditorCamera camera = new EditorCamera();
        final EditorSelection selection = new EditorSelection();
        final EditorApp.EditorState state;

        Harness(Scene scene, Path scenePath) {
            state = new EditorApp.EditorState(scene, scenePath);
        }

        void frame(InputSnapshot input) {
            // The real loop runs the scheduler before input, so
            // world matrices are fresh when picking and the gizmo
            // read them.
            scheduler.update(state.scene, 1f / 60f);
            EditorApp.handleInput(input, 1f / 60f, state, camera, layout, selection, regions,
                    WIDTH, HEIGHT, ui.focusedTextField());
            EditorApp.buildUi(ui, input, state, selection, camera, regions);
        }

        void idle() {
            frame(InputSnapshot.idle());
        }

        /** A click: press and release at the same point. */
        void click(float x, float y) {
            frame(mouse(x, y, true, true, false));
            frame(mouse(x, y, false, false, true));
        }

        /** A drag: press, move, release. */
        void drag(float fromX, float fromY, float toX, float toY) {
            frame(mouse(fromX, fromY, true, true, false));
            frame(mouse(toX, toY, true, false, false));
            frame(mouse(toX, toY, false, false, true));
        }
    }

    private static InputSnapshot mouse(float x, float y, boolean leftDown,
                                       boolean leftClicked, boolean leftReleased) {
        return new InputSnapshot(x, y, leftDown, leftClicked, leftReleased,
                false, false, false, false, 0, Set.of(), Set.of(), "",
                false, false, false);
    }

    private static InputSnapshot key(String key) {
        return new InputSnapshot(0, 0, false, false, false,
                false, false, false, false, 0, Set.of(), Set.of(key), "",
                false, false, false);
    }

    private static InputSnapshot ctrlKey(String key) {
        return new InputSnapshot(0, 0, false, false, false,
                false, false, false, false, 0, Set.of(), Set.of(key), "",
                false, true, false);
    }

    private static InputSnapshot typed(String text) {
        return new InputSnapshot(0, 0, false, false, false,
                false, false, false, false, 0, Set.of(), Set.of(), text,
                false, false, false);
    }

    private static Scene sceneWithCube() {
        Scene scene = new Scene("Details");
        Entity cube = scene.createEntity("Cube");
        scene.addComponent(cube, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cube, new MeshRenderer("primitive:cube"));
        return scene;
    }

    @Test
    void scrubPositionXThenUndoThenRedo(@TempDir Path temp) {
        Scene scene = sceneWithCube();
        Entity cube = scene.getEntity(1);
        Harness harness = new Harness(scene, temp.resolve("details.scene.json"));
        harness.selection.select(cube);
        harness.idle();

        // Drag Position X +10px at step 0.1: +1.0.
        harness.drag(869, 286, 879, 286);
        assertEquals(2.0f, scene.getComponent(cube, Transform.class).position().x(), 0.001f);
        assertTrue(harness.state.dirty);
        assertEquals(1, harness.state.undoStack.depth(),
                "One drag must be one undo entry");

        harness.frame(ctrlKey("Z"));
        assertEquals(1.0f, scene.getComponent(cube, Transform.class).position().x(), 0.001f);
        harness.frame(ctrlKey("Y"));
        assertEquals(2.0f, scene.getComponent(cube, Transform.class).position().x(), 0.001f);
    }

    @Test
    void renameViaTextFieldThenUndo(@TempDir Path temp) {
        Scene scene = sceneWithCube();
        Entity cube = scene.getEntity(1);
        Harness harness = new Harness(scene, temp.resolve("details.scene.json"));
        harness.selection.select(cube);
        harness.idle();

        harness.click(900, 238);
        for (int index = 0; index < 4; index++) {
            harness.frame(key("BACKSPACE"));
        }
        harness.frame(typed("Renamed"));
        harness.frame(key("ENTER"));
        assertEquals("Renamed", scene.nameOf(cube));
        assertTrue(harness.state.dirty);
        assertEquals(1, harness.state.undoStack.depth());

        harness.frame(ctrlKey("Z"));
        assertEquals("Cube", scene.nameOf(cube));
    }

    @Test
    void typedNonNumberKeepsTheValue(@TempDir Path temp) {
        Scene scene = sceneWithCube();
        Entity cube = scene.getEntity(1);
        Harness harness = new Harness(scene, temp.resolve("details.scene.json"));
        harness.selection.select(cube);
        harness.idle();

        // Click Position X without dragging: it becomes a text edit.
        harness.click(869, 286);
        harness.frame(key("BACKSPACE"));
        harness.frame(typed("abc"));
        harness.frame(key("ENTER"));
        assertEquals(1.0f, scene.getComponent(cube, Transform.class).position().x(), 0.001f);
        assertTrue(harness.state.status.contains("Not a number"),
                "A bad value must say so, got '" + harness.state.status + "'");
        assertEquals(0, harness.state.undoStack.depth(),
                "A refused value must not leave an undo entry");
    }

    @Test
    void meshRendererSectionExpands(@TempDir Path temp) {
        Scene scene = sceneWithCube();
        Entity cube = scene.getEntity(1);
        Harness harness = new Harness(scene, temp.resolve("details.scene.json"));
        harness.selection.select(cube);
        harness.idle();

        assertTrue(harness.state.collapsedSections.contains("MeshRenderer"));
        harness.click(800, 358);
        assertFalse(harness.state.collapsedSections.contains("MeshRenderer"));
    }

    @Test
    void multiSelectScrubMovesBothThenUndoRestoresBoth(@TempDir Path temp) {
        Scene scene = new Scene("Multi");
        Entity first = scene.createEntity("One");
        scene.addComponent(first, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        Entity second = scene.createEntity("Two");
        scene.addComponent(second, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        Harness harness = new Harness(scene, temp.resolve("multi.scene.json"));
        harness.selection.select(first);
        harness.selection.add(second);
        harness.idle();

        // The multi-select position.X row is the first row, y=274.
        harness.drag(900, 286, 910, 286);
        assertEquals(2.0f, scene.getComponent(first, Transform.class).position().x(), 0.001f);
        assertEquals(2.0f, scene.getComponent(second, Transform.class).position().x(), 0.001f);
        assertEquals(1, harness.state.undoStack.depth(),
                "One multi-select drag must be one undo entry");

        harness.frame(ctrlKey("Z"));
        assertEquals(1.0f, scene.getComponent(first, Transform.class).position().x(), 0.001f);
        assertEquals(1.0f, scene.getComponent(second, Transform.class).position().x(), 0.001f);
    }
}

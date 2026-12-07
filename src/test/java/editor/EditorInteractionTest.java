package editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import assets.AssetDatabase;
import scene.Entity;
import scene.MeshRenderer;
import scene.Parent;
import scene.Scene;
import scene.SceneSerializer;
import scene.SpriteRenderer;
import scene.SystemScheduler;
import scene.Transform;
import scene.Vec3;
import ui.minimal.UiContext;
import ui.minimal.UiRect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration layer: the editor's interactions (Chapter 04) —
 * delete and undo-delete, outliner reparent, gizmo drag, the save
 * prompt, and the content browser — driven through real frames at
 * 1024x576. Fails if any of them crashes, refuses wrongly, or
 * leaves the scene in a state undo cannot repair.
 *
 * <p>Rects at 1024x576: viewport (0,48,736,366 — the status bar
 * took 22px); outliner rows start y=110, 22 high; browser
 * content y=446, cards from (136,476,180,56) in steps of 188;
 * save-prompt Save (156,242), Don't Save (244,242), Cancel
 * (352,242), each 24 high; toolbar buttons y=8..32.
 */
@Tag("integration")
public class EditorInteractionTest {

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
            scheduler.update(state.scene, 1f / 60f);
            EditorApp.handleInput(input, 1f / 60f, state, camera, layout, selection, regions,
                    WIDTH, HEIGHT, ui.focusedTextField());
            EditorApp.buildUi(ui, input, state, selection, camera, regions);
        }

        void idle() {
            frame(InputSnapshot.idle());
        }

        void click(float x, float y) {
            frame(mouse(x, y, true, true, false));
            frame(mouse(x, y, false, false, true));
        }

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

    private static Scene sceneWithCube() {
        Scene scene = new Scene("Interaction");
        Entity cube = scene.createEntity("Cube");
        scene.addComponent(cube, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cube, new MeshRenderer("primitive:cube"));
        return scene;
    }

    @Test
    void deleteSelectedThenUndoRestoresIt(@TempDir Path temp) {
        Scene scene = sceneWithCube();
        Entity other = scene.createEntity("Other");
        scene.addComponent(other, new Transform(new Vec3(3, 0, 0), Vec3.ZERO, Vec3.ONE));
        Entity cube = scene.getEntity(1);
        Harness harness = new Harness(scene, temp.resolve("interaction.scene.json"));
        harness.selection.select(cube);
        harness.idle();

        harness.frame(key("DELETE"));
        assertEquals(1, scene.entityCount());
        assertNull(scene.getEntity(1), "The deleted entity must be gone");
        assertTrue(harness.state.dirty);

        harness.frame(ctrlKey("Z"));
        assertEquals(2, scene.entityCount());
        assertEquals("Cube", scene.nameOf(scene.getEntity(1)));
        assertEquals("Other", scene.nameOf(other));
    }

    @Test
    void outlinerDragOntoDescendantIsRefusedWithoutCrashing(@TempDir Path temp) {
        Scene scene = new Scene("Reparent");
        Entity parent = scene.createEntity("Parent");
        scene.addComponent(parent, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(parent, new MeshRenderer("primitive:cube"));
        Entity child = scene.createEntity("Child");
        scene.addComponent(child, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(child, new MeshRenderer("primitive:cube"));
        scene.addComponent(child, new Parent(parent.id));
        Harness harness = new Harness(scene, temp.resolve("reparent.scene.json"));
        harness.idle();

        List<OutlinerModel.Row> rows = OutlinerModel.rows(scene, "");
        assertEquals(parent, rows.get(0).entity());
        assertEquals(child, rows.get(1).entity());

        // Drag the parent row onto its own child row: a cycle.
        harness.drag(800, 121, 800, 143);
        assertEquals(parent.id,
                scene.getComponent(child, Parent.class).parentEntityId(),
                "A refused reparent must not change the scene");
        assertFalse(harness.state.status.isBlank());
    }

    @Test
    void gizmoDragMovesThenUndoRestores(@TempDir Path temp) {
        Scene scene = sceneWithCube();
        Entity cube = scene.getEntity(1);
        Harness harness = new Harness(scene, temp.resolve("gizmo.scene.json"));
        harness.selection.select(cube);
        harness.idle();

        UiRect viewport = harness.regions.viewport();
        float[] handle = Gizmo.project(new Vec3(0.5f, 0, 0), harness.camera, viewport);
        assertNotNull(handle, "The gizmo X handle must project in front of the camera");
        harness.drag(handle[0], handle[1], handle[0] + 40, handle[1]);
        float moved = scene.getComponent(cube, Transform.class).position().x();
        assertTrue(moved > 0.2f, "A gizmo drag right must move +X, got " + moved);
        assertEquals(1, harness.state.undoStack.depth(),
                "One gizmo drag must be one undo entry");

        harness.frame(ctrlKey("Z"));
        assertEquals(0.0f, scene.getComponent(cube, Transform.class).position().x(), 0.001f);
    }

    @Test
    void savePromptSaveWritesAndCloses(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("prompt.scene.json");
        Scene scene = sceneWithCube();
        new SceneSerializer().save(scene, scenePath);
        Harness harness = new Harness(scene, scenePath);
        harness.idle();

        // Rename, so the save has something new to write.
        scene.addComponent(scene.getEntity(1), new scene.Name("Renamed"));
        harness.state.dirty = true;
        harness.state.savePrompt = EditorApp.SavePrompt.CLOSE;
        harness.click(196, 254);
        assertEquals(EditorApp.SavePrompt.NONE, harness.state.savePrompt);
        assertTrue(harness.state.closing);
        assertFalse(harness.state.dirty);
        Scene reloaded = new SceneSerializer().load(scenePath);
        assertEquals("Renamed", reloaded.nameOf(reloaded.getEntity(1)));
    }

    @Test
    void savePromptDontSaveClosesWithoutWriting(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("prompt.scene.json");
        Scene scene = sceneWithCube();
        new SceneSerializer().save(scene, scenePath);
        Harness harness = new Harness(scene, scenePath);
        harness.idle();

        scene.addComponent(scene.getEntity(1), new scene.Name("Renamed"));
        harness.state.dirty = true;
        harness.state.savePrompt = EditorApp.SavePrompt.CLOSE;
        harness.click(294, 254);
        assertEquals(EditorApp.SavePrompt.NONE, harness.state.savePrompt);
        assertTrue(harness.state.closing);
        Scene reloaded = new SceneSerializer().load(scenePath);
        assertEquals("Cube", reloaded.nameOf(reloaded.getEntity(1)));
    }

    @Test
    void savePromptCancelKeepsEditing(@TempDir Path temp) {
        Path scenePath = temp.resolve("prompt.scene.json");
        Scene scene = sceneWithCube();
        Harness harness = new Harness(scene, scenePath);
        harness.state.dirty = true;
        harness.state.savePrompt = EditorApp.SavePrompt.CLOSE;
        harness.click(372, 254);
        assertEquals(EditorApp.SavePrompt.NONE, harness.state.savePrompt);
        assertFalse(harness.state.closing);
        assertTrue(harness.state.dirty);
    }

    @Test
    void openPromptCancelDropsTheQueuedOpen(@TempDir Path temp) {
        Scene scene = sceneWithCube();
        Harness harness = new Harness(scene, temp.resolve("open.scene.json"));
        harness.state.dirty = true;
        EditorApp.requestOpenScene(harness.state, temp.resolve("other.scene.json"));
        assertEquals(EditorApp.SavePrompt.OPEN, harness.state.savePrompt);
        assertNotNull(harness.state.pendingSceneOpen);
        harness.click(372, 254);
        assertEquals(EditorApp.SavePrompt.NONE, harness.state.savePrompt);
        assertNull(harness.state.pendingSceneOpen);
        assertFalse(harness.state.closing);
    }

    // ------------------------------------------------------------------ browser

    /** A temp assets root with one material, one texture and one scene, plus a database. */
    private static AssetDatabase databaseWithAssets(Path root) throws Exception {
        Path texture = root.resolve("textures/brick.png");
        Files.createDirectories(texture.getParent());
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.RED);
        graphics.fillRect(0, 0, 32, 32);
        graphics.dispose();
        ImageIO.write(image, "png", texture.toFile());
        Path material = root.resolve("materials/red.material.json");
        Files.createDirectories(material.getParent());
        Files.writeString(material, """
                {"format": "material", "formatVersion": 1, "name": "red",
                 "albedo": [1.0, 0.0, 0.0], "metallic": 0.0, "roughness": 0.9}
                """);
        Path blue = root.resolve("materials/blue.material.json");
        Files.writeString(blue, """
                {"format": "material", "formatVersion": 1, "name": "blue",
                 "albedo": [0.0, 0.0, 1.0], "metallic": 0.0, "roughness": 0.9}
                """);
        Path scene = root.resolve("scenes/room.scene.json");
        Files.createDirectories(scene.getParent());
        Files.writeString(scene, """
                {"format": "engine-scene", "formatVersion": 1, "name": "Room", "entities": []}
                """);
        return new AssetDatabase(root).load();
    }

    /** Cards at the root, sorted by id: blue material, red material, room scene, brick texture. */
    private static Harness browserHarness(Path assetsRoot) throws Exception {
        Scene scene = sceneWithCube();
        Harness harness = new Harness(scene, assetsRoot.resolve("browser.scene.json"));
        harness.state.database = databaseWithAssets(assetsRoot);
        harness.state.thumbnails = new ThumbnailCache(assetsRoot);
        harness.idle();
        return harness;
    }

    @Test
    void browserCardClickSelectsThenReimportReports(@TempDir Path temp) throws Exception {
        Harness harness = browserHarness(temp);
        harness.click(226, 504);
        assertEquals("materials/blue.material.json", harness.state.browserSelected);
        harness.click(116, 458);
        assertEquals("Reimported 'materials/blue.material.json'", harness.state.status);
    }

    @Test
    void browserDoubleClickSceneQueuesTheOpen(@TempDir Path temp) throws Exception {
        Harness harness = browserHarness(temp);
        harness.click(602, 504);
        harness.click(602, 504);
        assertEquals(temp.resolve("scenes/room.scene.json"), harness.state.pendingSceneOpen);
        assertEquals(EditorApp.SavePrompt.NONE, harness.state.savePrompt);
    }

    @Test
    void browserDragTextureToViewportPlacesASprite(@TempDir Path temp) throws Exception {
        Harness harness = browserHarness(temp);
        int before = harness.state.scene.entityCount();
        harness.drag(790, 504, 368, 242);
        assertEquals(before + 1, harness.state.scene.entityCount());
        Entity placed = harness.state.scene.getEntity(before + 1);
        assertNotNull(placed, "The placed entity must exist");
        SpriteRenderer sprite = harness.state.scene.getComponent(placed, SpriteRenderer.class);
        assertNotNull(sprite, "A dragged texture must place a sprite");
        assertEquals("textures/brick.png", sprite.textureAssetId());
    }

    @Test
    void browserDragOutsideTheViewportPlacesNothing(@TempDir Path temp) throws Exception {
        Harness harness = browserHarness(temp);
        int before = harness.state.scene.entityCount();
        harness.drag(790, 504, 900, 300);
        assertEquals(before, harness.state.scene.entityCount());
        assertTrue(harness.state.status.contains("nothing placed"),
                "A drop outside the viewport must say so, got '" + harness.state.status + "'");
    }

    private static InputSnapshot shiftKey(String key) {
        return new InputSnapshot(0, 0, false, false, false,
                false, false, false, false, 0, Set.of(), Set.of(key), "",
                true, false, false);
    }

    @Test
    void f5StartsPlayAndShiftF5StopsRestoringByteIdentical() {
        Scene scene = sceneWithCube();
        String before = new SceneSerializer().toJson(scene);
        Harness harness = new Harness(scene, Path.of("interaction.scene.json"));

        harness.frame(key("F5"));
        assertTrue(harness.state.playMode.isPlaying());

        // A system moving an entity mid-play: the change Stop must undo.
        scene.getComponent(scene.getEntity(1), Transform.class).setPosition(new Vec3(5, 0, -3));
        assertFalse(before.equals(new SceneSerializer().toJson(scene)));

        harness.frame(shiftKey("F5"));
        assertTrue(harness.state.playMode.isEditing());
        assertEquals(before, new SceneSerializer().toJson(scene));
        assertTrue(harness.state.status.contains("restored exactly"),
                "Stop must say the scene was restored, got '" + harness.state.status + "'");
    }

    @Test
    void doubleF5IsANoOp() {
        Harness harness = new Harness(sceneWithCube(), Path.of("interaction.scene.json"));
        harness.frame(key("F5"));
        assertTrue(harness.state.playMode.isPlaying());
        harness.frame(key("F5"));
        assertTrue(harness.state.playMode.isPlaying());
        assertTrue(harness.state.status.contains("Already playing"),
                "A second Play must say so, got '" + harness.state.status + "'");
        harness.frame(shiftKey("F5"));
        assertTrue(harness.state.playMode.isEditing());
    }

    @Test
    void emptyScenePlayDoesNotCrash() {
        Harness harness = new Harness(new Scene("Empty"), Path.of("empty.scene.json"));
        harness.frame(key("F5"));
        assertTrue(harness.state.playMode.isPlaying());
        harness.idle();
        harness.frame(shiftKey("F5"));
        assertTrue(harness.state.playMode.isEditing());
        assertEquals(0, harness.state.scene.entityCount());
    }

    @Test
    void deleteIsIgnoredWhilePlaying() {
        Scene scene = sceneWithCube();
        Harness harness = new Harness(scene, Path.of("interaction.scene.json"));
        harness.selection.select(scene.getEntity(1));
        harness.frame(key("F5"));
        harness.frame(key("DELETE"));
        assertNotNull(scene.getEntity(1), "Delete must not act while playing");
        harness.frame(shiftKey("F5"));
        assertNotNull(scene.getEntity(1));
    }

    @Test
    void ctrlSDoesNotSaveWhilePlaying(@TempDir Path temp) throws Exception {
        Scene scene = sceneWithCube();
        Path file = temp.resolve("interaction.scene.json");
        new SceneSerializer().save(scene, file);
        String before = Files.readString(file, java.nio.charset.StandardCharsets.UTF_8);
        Harness harness = new Harness(scene, file);
        harness.frame(key("F5"));
        harness.frame(ctrlKey("S"));
        assertEquals(before, Files.readString(file, java.nio.charset.StandardCharsets.UTF_8),
                "Ctrl-S must not save while playing");
        harness.frame(shiftKey("F5"));
    }

    @Test
    void toolbarPlayPauseAndStopButtons() {
        Harness harness = new Harness(sceneWithCube(), Path.of("interaction.scene.json"));
        // Play, last in the toolbar (871, 8, 44, 24).
        harness.click(893, 20);
        assertTrue(harness.state.playMode.isPlaying());
        // Pause, first in the playing toolbar (8, 8, 52, 24).
        harness.click(34, 20);
        assertTrue(harness.state.playMode.isPaused());
        // Play again resumes; Stop, second in the playing toolbar (62, 8, 44, 24).
        harness.click(30, 20);
        assertTrue(harness.state.playMode.isPlaying());
        harness.click(84, 20);
        assertTrue(harness.state.playMode.isEditing());
    }

    @Test
    void toolbarStopButtonRestoresByteIdentical() {
        Scene scene = sceneWithCube();
        String before = new SceneSerializer().toJson(scene);
        Harness harness = new Harness(scene, Path.of("interaction.scene.json"));
        harness.click(893, 20);
        assertTrue(harness.state.playMode.isPlaying());
        scene.getComponent(scene.getEntity(1), Transform.class).setPosition(new Vec3(5, 0, -3));
        harness.click(84, 20);
        assertTrue(harness.state.playMode.isEditing());
        assertEquals(before, new SceneSerializer().toJson(scene));
    }

    @Test
    void pickModeAppliesAMaterialAndRefusesATexture(@TempDir Path temp) throws Exception {
        Harness harness = browserHarness(temp);
        Entity cube = harness.state.scene.getEntity(1);
        harness.selection.select(cube);
        harness.idle();
        // Expand the MeshRenderer section, then its material row's
        // Pick button (952,418,64,24) — below the panel's content
        // edge, so it is clipped from view (the ADR 0009 overflow,
        // now a cut-off instead of a spill), but it is still built
        // and clickable by coordinate.
        harness.click(800, 358);
        harness.click(984, 430);
        assertEquals("details:1:mesh.material", harness.state.pickField);

        harness.click(414, 504);
        assertEquals("materials/red.material.json",
                harness.state.scene.getComponent(cube, MeshRenderer.class).materialAssetId());
        assertNull(harness.state.pickField);

        harness.click(984, 430);
        harness.click(790, 504);
        assertTrue(harness.state.status.contains("not a"),
                "A texture cannot become a material, got '" + harness.state.status + "'");
        assertEquals("materials/red.material.json",
                harness.state.scene.getComponent(cube, MeshRenderer.class).materialAssetId());
    }
}

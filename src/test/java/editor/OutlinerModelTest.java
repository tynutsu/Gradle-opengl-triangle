package editor;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import scene.Entity;
import scene.MeshRenderer;
import scene.Parent;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the outliner tree, search and reparent — no GL.
 * Fails if the order, the filter, or the cycle check is wrong.
 */
@Tag("unit")
public class OutlinerModelTest {

    private static Scene sceneWithTree() {
        Scene scene = new Scene("Test");
        Entity zebra = scene.createEntity("Zebra");
        scene.addComponent(zebra, new Transform());
        Entity apple = scene.createEntity("Apple");
        scene.addComponent(apple, new Transform());
        Entity mango = scene.createEntity("Mango");
        scene.addComponent(mango, new Transform());
        scene.addComponent(mango, new Parent(apple.id));
        Entity child = scene.createEntity("Child");
        scene.addComponent(child, new Transform());
        scene.addComponent(child, new Parent(mango.id));
        return scene;
    }

    @Test
    void rowsAreAlphabeticalWithChildrenUnderParents() {
        List<OutlinerModel.Row> rows = OutlinerModel.rows(sceneWithTree(), "");
        assertEquals(List.of("Apple", "Mango", "Child", "Zebra"),
                rows.stream().map(OutlinerModel.Row::name).toList());
        assertEquals(List.of(0, 1, 2, 0),
                rows.stream().map(OutlinerModel.Row::depth).toList());
    }

    @Test
    void searchMatchesSubstringsAndKeepsAncestors() {
        List<OutlinerModel.Row> rows = OutlinerModel.rows(sceneWithTree(), "chil");
        // "Child" matches; its ancestors Apple and Mango are kept for context.
        assertEquals(List.of("Apple", "Mango", "Child"),
                rows.stream().map(OutlinerModel.Row::name).toList());
    }

    @Test
    void searchIsCaseInsensitive() {
        List<OutlinerModel.Row> rows = OutlinerModel.rows(sceneWithTree(), "ZEB");
        assertEquals(List.of("Zebra"), rows.stream().map(OutlinerModel.Row::name).toList());
    }

    @Test
    void searchWithNoMatchShowsNothing() {
        assertTrue(OutlinerModel.rows(sceneWithTree(), "qqq").isEmpty());
    }

    @Test
    void emptySceneHasNoRows() {
        assertTrue(OutlinerModel.rows(new Scene("Empty"), "").isEmpty());
    }

    @Test
    void reparentMovesTheEntity() {
        Scene scene = sceneWithTree();
        Entity zebra = scene.getEntity(1);
        Entity apple = scene.getEntity(2);
        OutlinerModel.ReparentResult result = OutlinerModel.reparent(scene, zebra, apple);
        assertTrue(result.ok());
        assertEquals(apple.id, scene.getComponent(zebra, Parent.class).parentEntityId());
    }

    @Test
    void reparentToRootClearsTheParent() {
        Scene scene = sceneWithTree();
        Entity mango = scene.getEntity(3);
        OutlinerModel.ReparentResult result = OutlinerModel.reparent(scene, mango, null);
        assertTrue(result.ok());
        assertNull(scene.getComponent(mango, Parent.class));
    }

    @Test
    void reparentOntoItselfIsRefused() {
        Scene scene = sceneWithTree();
        Entity apple = scene.getEntity(2);
        OutlinerModel.ReparentResult result = OutlinerModel.reparent(scene, apple, apple);
        assertFalse(result.ok());
        assertTrue(result.message().contains("itself"));
        assertNull(scene.getComponent(apple, Parent.class));
    }

    @Test
    void reparentUnderADescendantIsRefused() {
        Scene scene = sceneWithTree();
        Entity apple = scene.getEntity(2);
        Entity child = scene.getEntity(4);
        OutlinerModel.ReparentResult result = OutlinerModel.reparent(scene, apple, child);
        assertFalse(result.ok());
        assertTrue(result.message().contains("cycle"));
        assertNull(scene.getComponent(apple, Parent.class));
    }

    @Test
    void reparentToCurrentParentIsAHarmlessNoOp() {
        Scene scene = sceneWithTree();
        Entity mango = scene.getEntity(3);
        Entity apple = scene.getEntity(2);
        OutlinerModel.ReparentResult result = OutlinerModel.reparent(scene, mango, apple);
        assertTrue(result.ok());
        assertEquals(apple.id, scene.getComponent(mango, Parent.class).parentEntityId());
    }

    @Test
    void warningDotFlagsMissingMesh() {
        Scene scene = new Scene("Test");
        Entity good = scene.createEntity("Good");
        scene.addComponent(good, new MeshRenderer("primitive:cube"));
        Entity bad = scene.createEntity("Bad");
        scene.addComponent(bad, new MeshRenderer("mesh:does-not-exist"));
        assertFalse(OutlinerModel.hasWarning(scene, good));
        assertTrue(OutlinerModel.hasWarning(scene, bad));
    }

    @Test
    void typeIconFollowsComponents() {
        Scene scene = new Scene("Test");
        Entity mesh = scene.createEntity("Mesh");
        scene.addComponent(mesh, new MeshRenderer("primitive:cube"));
        Entity empty = scene.createEntity("Empty");
        assertEquals(OutlinerModel.EntityType.MESH, OutlinerModel.typeOf(scene, mesh));
        assertEquals(OutlinerModel.EntityType.EMPTY, OutlinerModel.typeOf(scene, empty));
    }

    @Test
    void invisibleEntityStillListsButReportsHidden() {
        Scene scene = new Scene("Test");
        Entity hidden = scene.createEntity("Hidden");
        scene.addComponent(hidden, new MeshRenderer("primitive:cube", "material:white", false, 0));
        List<OutlinerModel.Row> rows = OutlinerModel.rows(scene, "");
        assertEquals(1, rows.size());
        assertFalse(rows.get(0).visible());
    }
}

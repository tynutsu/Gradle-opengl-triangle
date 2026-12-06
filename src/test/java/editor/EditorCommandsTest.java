package editor;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import scene.Camera;
import scene.Entity;
import scene.Light;
import scene.MeshRenderer;
import scene.Parent;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the editor commands (Chapter 04 §4.5) — every
 * mutation as a command, undoable and redoable exactly. Fails if
 * a command's undo does not restore the scene, or a refused
 * command mutates anything.
 */
@Tag("unit")
public class EditorCommandsTest {

    private static Scene sceneWithParentAndChild() {
        Scene scene = new Scene("Commands");
        Entity parent = scene.createEntity("Parent");
        scene.addComponent(parent, new Transform(new Vec3(1, 0, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(parent, new MeshRenderer("primitive:cube"));
        Entity child = scene.createEntity("Child");
        scene.addComponent(child, new Transform(new Vec3(0, 1, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(child, new Parent(parent.id));
        return scene;
    }

    @Test
    void setPropertyRoundTripRestoresTheTransformExactly() {
        Scene scene = new Scene("Commands");
        Entity entity = scene.createEntity("Wall");
        scene.addComponent(entity, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        UndoStack stack = new UndoStack();
        Transform before = new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE);
        Transform after = new Transform(new Vec3(4, 5, 6), Vec3.ZERO, Vec3.ONE);
        stack.execute(new SetPropertyCommand(scene, entity, Transform.class, before, after, "Move Wall"));
        assertEquals(new Vec3(4, 5, 6), scene.getComponent(entity, Transform.class).position());
        stack.undo();
        assertEquals(new Vec3(1, 2, 3), scene.getComponent(entity, Transform.class).position());
        stack.redo();
        assertEquals(new Vec3(4, 5, 6), scene.getComponent(entity, Transform.class).position());
    }

    @Test
    void setPropertyRefusesWhenTheComponentChangedUnderIt() {
        Scene scene = new Scene("Commands");
        Entity entity = scene.createEntity("Wall");
        scene.addComponent(entity, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        Transform before = new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE);
        Transform after = new Transform(new Vec3(4, 5, 6), Vec3.ZERO, Vec3.ONE);
        SetPropertyCommand command = new SetPropertyCommand(scene, entity, Transform.class, before, after, "Move Wall");
        scene.addComponent(entity, new Transform(new Vec3(9, 9, 9), Vec3.ZERO, Vec3.ONE));
        assertThrows(IllegalStateException.class, command::execute);
        assertEquals(new Vec3(9, 9, 9), scene.getComponent(entity, Transform.class).position());
    }

    @Test
    void createUndoRedoKeepsTheSameId() {
        Scene scene = new Scene("Commands");
        UndoStack stack = new UndoStack();
        CreateEntityCommand create = new CreateEntityCommand(scene, "Cube", -1, List.of(
                new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE),
                new MeshRenderer("primitive:cube")));
        stack.execute(create);
        Entity created = create.createdEntity();
        assertNotNull(created);
        assertEquals("Cube", scene.nameOf(created));
        long id = created.id;
        stack.undo();
        assertNull(scene.getEntity(id));
        stack.redo();
        assertNotNull(scene.getEntity(id));
        assertEquals("Cube", scene.nameOf(scene.getEntity(id)));
    }

    private static Entity entityNamed(Scene scene, String name) {
        for (Entity entity : scene.entities()) {
            if (scene.nameOf(entity).equals(name)) {
                return entity;
            }
        }
        throw new IllegalStateException("No entity named '" + name + "'");
    }

    @Test
    void deleteUndoRestoresTheSubtreeExactly() {
        Scene scene = sceneWithParentAndChild();
        Entity parent = entityNamed(scene, "Parent");
        Entity child = entityNamed(scene, "Child");
        UndoStack stack = new UndoStack();
        stack.execute(new DeleteEntityCommand(scene, parent));
        assertNull(scene.getEntity(parent.id));
        assertNull(scene.getEntity(child.id));
        assertEquals(0, scene.entityCount());
        stack.undo();
        assertNotNull(scene.getEntity(parent.id));
        assertNotNull(scene.getEntity(child.id));
        assertEquals("Parent", scene.nameOf(scene.getEntity(parent.id)));
        assertEquals("Child", scene.nameOf(scene.getEntity(child.id)));
        assertEquals(parent.id, scene.getComponent(scene.getEntity(child.id), Parent.class).parentEntityId());
        stack.redo();
        assertEquals(0, scene.entityCount());
    }

    @Test
    void deleteOfAnUnknownEntityIsRefused() {
        Scene scene = new Scene("Commands");
        Entity ghost = new Entity(999);
        assertThrows(IllegalArgumentException.class, () -> new DeleteEntityCommand(scene, ghost));
    }

    @Test
    void reparentUndoRestoresTheParent() {
        Scene scene = sceneWithParentAndChild();
        Entity parent = entityNamed(scene, "Parent");
        Entity child = entityNamed(scene, "Child");
        UndoStack stack = new UndoStack();
        stack.execute(new ReparentCommand(scene, child, null));
        assertNull(scene.getComponent(child, Parent.class));
        stack.undo();
        assertEquals(parent.id, scene.getComponent(child, Parent.class).parentEntityId());
    }

    @Test
    void selfReparentIsRefusedWithoutMutating() {
        Scene scene = sceneWithParentAndChild();
        Entity parent = entityNamed(scene, "Parent");
        assertThrows(IllegalStateException.class,
                () -> new ReparentCommand(scene, parent, parent).execute());
        assertNull(scene.getComponent(parent, Parent.class));
    }

    @Test
    void reparentOntoADescendantIsRefusedWithoutMutating() {
        Scene scene = sceneWithParentAndChild();
        Entity parent = entityNamed(scene, "Parent");
        Entity child = entityNamed(scene, "Child");
        assertThrows(IllegalStateException.class,
                () -> new ReparentCommand(scene, parent, child).execute());
        assertNull(scene.getComponent(parent, Parent.class));
        assertEquals(parent.id, scene.getComponent(child, Parent.class).parentEntityId());
    }

    @Test
    void addAndRemoveComponentRoundTrip() {
        Scene scene = new Scene("Commands");
        Entity entity = scene.createEntity("Empty");
        scene.addComponent(entity, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        UndoStack stack = new UndoStack();
        Light light = new Light(Light.Type.POINT, new Vec3(1, 1, 1), 2.0f, 8.0f,
                Light.DEFAULT_INNER_CONE_DEGREES, Light.DEFAULT_OUTER_CONE_DEGREES,
                false, Light.DEFAULT_SHADOW_MAP_SIZE);
        stack.execute(new AddComponentCommand(scene, entity, light));
        assertNotNull(scene.getComponent(entity, Light.class));
        stack.undo();
        assertNull(scene.getComponent(entity, Light.class));
        stack.redo();
        assertNotNull(scene.getComponent(entity, Light.class));
        stack.execute(new RemoveComponentCommand(scene, entity, Light.class));
        assertNull(scene.getComponent(entity, Light.class));
        stack.undo();
        assertNotNull(scene.getComponent(entity, Light.class));
        assertEquals(2.0f, scene.getComponent(entity, Light.class).intensity(), 0.001f);
    }

    @Test
    void moveEntitiesMovesAllAndUndoesAll() {
        Scene scene = new Scene("Commands");
        Entity first = scene.createEntity("One");
        scene.addComponent(first, new Transform(new Vec3(0, 0, 0), Vec3.ZERO, Vec3.ONE));
        Entity second = scene.createEntity("Two");
        scene.addComponent(second, new Transform(new Vec3(10, 0, 0), Vec3.ZERO, Vec3.ONE));
        UndoStack stack = new UndoStack();
        stack.execute(new MoveEntitiesCommand(scene,
                java.util.Map.of(
                        first, new Transform(new Vec3(0, 0, 0), Vec3.ZERO, Vec3.ONE),
                        second, new Transform(new Vec3(10, 0, 0), Vec3.ZERO, Vec3.ONE)),
                java.util.Map.of(
                        first, new Transform(new Vec3(1, 0, 0), Vec3.ZERO, Vec3.ONE),
                        second, new Transform(new Vec3(11, 0, 0), Vec3.ZERO, Vec3.ONE)),
                "Move 2 entities"));
        assertEquals(new Vec3(1, 0, 0), scene.getComponent(first, Transform.class).position());
        assertEquals(new Vec3(11, 0, 0), scene.getComponent(second, Transform.class).position());
        stack.undo();
        assertEquals(new Vec3(0, 0, 0), scene.getComponent(first, Transform.class).position());
        assertEquals(new Vec3(10, 0, 0), scene.getComponent(second, Transform.class).position());
    }

    @Test
    void compositeCameraSwitchIsOneUndoStep() {
        Scene scene = new Scene("Commands");
        Entity first = scene.createEntity("Cam A");
        scene.addComponent(first, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(first, new Camera());
        Entity second = scene.createEntity("Cam B");
        scene.addComponent(second, new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE));
        Camera secondCamera = new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, false);
        scene.addComponent(second, secondCamera);
        assertTrue(scene.getComponent(first, Camera.class).isMain());
        assertFalse(scene.getComponent(second, Camera.class).isMain());
        UndoStack stack = new UndoStack();
        List<EditorCommand> commands = List.of(
                new SetPropertyCommand(scene, first, Camera.class,
                        scene.getComponent(first, Camera.class),
                        new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, false),
                        "Unset main camera of Cam A"),
                new SetPropertyCommand(scene, second, Camera.class, secondCamera,
                        new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, true),
                        "Set main camera to Cam B"));
        stack.execute(new CompositeCommand(commands, "Set main camera to Cam B"));
        assertFalse(scene.getComponent(first, Camera.class).isMain());
        assertTrue(scene.getComponent(second, Camera.class).isMain());
        stack.undo();
        assertTrue(scene.getComponent(first, Camera.class).isMain());
        assertFalse(scene.getComponent(second, Camera.class).isMain());
        assertEquals(0, stack.depth());
        assertTrue(stack.canRedo());
    }
}

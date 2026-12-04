package scene;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the Scene API — entities, components, names, the
 * hierarchy. No GL context, no files. Fails if ids or names can
 * collide, if a lookup misses, or if destroying a parent orphans
 * its children.
 */
@Tag("unit")
public class SceneTest {

    @Test
    void createAddGetHasRemoveComponents() {
        Scene scene = new Scene("Test");
        Entity entity = scene.createEntity("Hero");
        assertFalse(scene.hasComponent(entity, Transform.class));
        assertNull(scene.getComponent(entity, Transform.class));

        Transform transform = new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE);
        scene.addComponent(entity, transform);
        assertTrue(scene.hasComponent(entity, Transform.class));
        assertEquals(transform, scene.getComponent(entity, Transform.class));
        assertEquals(new Name("Hero"), scene.getComponent(entity, Name.class));

        scene.removeComponent(entity, Transform.class);
        assertFalse(scene.hasComponent(entity, Transform.class));
    }

    @Test
    void entitiesWithFindsByOneOrTwoComponents() {
        Scene scene = new Scene("Test");
        Entity withBoth = scene.createEntity("Both");
        scene.addComponent(withBoth, new Transform());
        scene.addComponent(withBoth, new MeshRenderer("primitive:triangle"));
        Entity transformOnly = scene.createEntity("TransformOnly");
        scene.addComponent(transformOnly, new Transform());
        Entity bare = scene.createEntity("Bare");

        assertEquals(List.of(withBoth, transformOnly), scene.entitiesWith(Transform.class));
        assertEquals(List.of(withBoth), scene.entitiesWith(Transform.class, MeshRenderer.class));
        assertEquals(List.of(withBoth), scene.entitiesWith(MeshRenderer.class));
        assertEquals(List.of(withBoth, transformOnly, bare), scene.entitiesWith(Name.class));
    }

    @Test
    void duplicateNameOnCreateIsRejected() {
        Scene scene = new Scene("Test");
        scene.createEntity("Hero");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> scene.createEntity("Hero"));
        assertTrue(error.getMessage().contains("Hero"));
    }

    @Test
    void renameDeduplicatesLikeTheEditor() {
        Scene scene = new Scene("Test");
        Entity a = scene.createEntity("Hero");
        Entity b = scene.createEntity("Sidekick");
        scene.rename(b, "Hero");
        assertEquals("Hero (2)", scene.nameOf(b));
        assertEquals("Hero", scene.nameOf(a));
        scene.rename(b, "Hero");
        assertEquals("Hero (3)", scene.nameOf(b));
        scene.rename(b, "Hero (3)");
        assertEquals("Hero (3)", scene.nameOf(b), "Renaming to its own name is a no-op");
    }

    @Test
    void destroyEntityCascadesToDescendants() {
        Scene scene = new Scene("Test");
        Entity parent = scene.createEntity("Parent");
        Entity child = scene.createEntity("Child");
        scene.addComponent(child, new Parent(parent.id));
        Entity grandchild = scene.createEntity("Grandchild");
        scene.addComponent(grandchild, new Parent(child.id));
        Entity unrelated = scene.createEntity("Unrelated");

        scene.destroyEntity(parent);
        assertEquals(1, scene.entityCount());
        assertEquals(List.of(unrelated), scene.entities());
        assertNull(scene.getEntity(child.id));
        assertNull(scene.getEntity(grandchild.id));
    }

    @Test
    void removingNameIsNotAllowed() {
        Scene scene = new Scene("Test");
        Entity entity = scene.createEntity("Hero");
        assertThrows(UnsupportedOperationException.class,
                () -> scene.removeComponent(entity, Name.class));
    }

    @Test
    void unknownEntityIsRejected() {
        Scene scene = new Scene("Test");
        Entity stranger = new Entity(99);
        assertThrows(IllegalArgumentException.class, () -> scene.addComponent(stranger, new Transform()));
        assertThrows(IllegalArgumentException.class, () -> scene.nameOf(stranger));
    }
}

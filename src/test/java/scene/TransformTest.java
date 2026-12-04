package scene;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: transform composition, YXZ order and the dirty-flag
 * guarantee — no GL context, no files. Fails if a parent move does
 * not move its children, if static scenes cost per-frame transform
 * work, or if a parent cycle loops instead of failing.
 */
@Tag("unit")
public class TransformTest {

    private static final float EPSILON = 1e-5f;

    @Test
    void yxzCompositionHandComputedCase() {
        // Chapter 02 §2.6 test 1: parent at (1,0,0) rotated 90° around
        // Y, child at local (1,0,0) -> child world is (1,0,-1).
        Scene scene = new Scene("Test");
        Entity parent = scene.createEntity("Parent");
        Transform parentTransform = new Transform(new Vec3(1, 0, 0), new Vec3(0, 90, 0), Vec3.ONE);
        scene.addComponent(parent, parentTransform);
        Entity child = scene.createEntity("Child");
        scene.addComponent(child, new Transform(new Vec3(1, 0, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(child, new Parent(parent.id));

        new TransformSystem().update(scene, 1.0f / 60.0f);

        assertTrue(scene.getComponent(child, Transform.class).worldPosition()
                .epsilonEquals(new Vec3(1, 0, -1), EPSILON));
    }

    @Test
    void movingParentMovesChildByTheSameAmount() {
        // Chapter 02 §2.5 parent example: Triangle_B parented to
        // Triangle_A at local (0.6, 0, 0); moving Triangle_A by
        // (0, 0.5, 0) moves Triangle_B's world position by the same.
        Scene scene = new Scene("Test");
        Entity a = scene.createEntity("Triangle_A");
        Transform transformA = new Transform();
        scene.addComponent(a, transformA);
        Entity b = scene.createEntity("Triangle_B");
        scene.addComponent(b, new Transform(new Vec3(0.6f, 0, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(b, new Parent(a.id));

        TransformSystem system = new TransformSystem();
        system.update(scene, 1.0f / 60.0f);
        assertTrue(scene.getComponent(b, Transform.class).worldPosition()
                .epsilonEquals(new Vec3(0.6f, 0, 0), EPSILON));

        transformA.setPosition(new Vec3(0, 0.5f, 0));
        system.update(scene, 1.0f / 60.0f);
        assertTrue(scene.getComponent(b, Transform.class).worldPosition()
                .epsilonEquals(new Vec3(0.6f, 0.5f, 0), EPSILON));
    }

    @Test
    void dirtyFlagPropagationAndSecondUpdateCostsNothing() {
        // Chapter 02 §2.6 test 2: changing a parent marks descendants
        // dirty; a second update with no changes recomputes zero.
        Scene scene = new Scene("Test");
        Entity parent = scene.createEntity("Parent");
        Transform parentTransform = new Transform();
        scene.addComponent(parent, parentTransform);
        Entity child = scene.createEntity("Child");
        scene.addComponent(child, new Transform());
        scene.addComponent(child, new Parent(parent.id));

        TransformSystem system = new TransformSystem();
        system.update(scene, 1.0f / 60.0f);
        assertEquals(2, system.recomputationCount(), "First update computes both matrices");
        system.update(scene, 1.0f / 60.0f);
        assertEquals(2, system.recomputationCount(), "Second update with no changes recomputes nothing");

        parentTransform.setPosition(new Vec3(1, 0, 0));
        system.update(scene, 1.0f / 60.0f);
        assertEquals(4, system.recomputationCount(),
                "Moving the parent recomputes the parent and the child, nothing else");
        system.update(scene, 1.0f / 60.0f);
        assertEquals(4, system.recomputationCount(), "And then it is quiet again");
    }

    @Test
    void hundredStaticEntitiesCostNoPerFrameTransformWork() {
        // Chapter 02 §2.7: 100 static entities cost no per-frame
        // transform work.
        Scene scene = new Scene("Test");
        for (int i = 0; i < 100; i++) {
            Entity entity = scene.createEntity("Entity_" + i);
            scene.addComponent(entity, new Transform(new Vec3(i, 0, 0), Vec3.ZERO, Vec3.ONE));
        }
        TransformSystem system = new TransformSystem();
        system.update(scene, 1.0f / 60.0f);
        assertEquals(100, system.recomputationCount(), "First update computes each matrix once");
        system.update(scene, 1.0f / 60.0f);
        assertEquals(100, system.recomputationCount(), "Second update recomputes nothing");
    }

    @Test
    void parentCycleFailsFastNamingTheEntity() {
        Scene scene = new Scene("Test");
        Entity a = scene.createEntity("A");
        scene.addComponent(a, new Transform());
        Entity b = scene.createEntity("B");
        scene.addComponent(b, new Transform());
        scene.addComponent(a, new Parent(b.id));
        scene.addComponent(b, new Parent(a.id));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new TransformSystem().update(scene, 1.0f / 60.0f));
        assertTrue(error.getMessage().contains("cycle"), "Error should name the problem: " + error.getMessage());
    }

    @Test
    void transformDefaults() {
        Transform transform = new Transform();
        assertEquals(Vec3.ZERO, transform.position());
        assertEquals(Vec3.ZERO, transform.rotationEulerDegrees());
        assertEquals(Vec3.ONE, transform.scale());
        assertTrue(transform.isDirty(), "A new transform starts dirty so its matrix is computed");
    }
}

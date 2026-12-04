package scene;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Recomputes world matrices from parents (Chapter 02 §2.3.3). The
 * world matrix is {@code T * R * S} of the entity composed with the
 * parent's world matrix, computed in parent-before-child order.
 *
 * <p>Dirty-flagging is the performance guarantee: changing a
 * {@link Transform} marks it dirty, and only dirty matrices — plus
 * the descendants of a recomputed parent — are recomputed. A scene
 * with no moving objects costs ~0 here. The parent-before-child
 * order is recomputed only when the hierarchy changes (tracked by
 * a fingerprint of entity ids and parent links), not every frame.</p>
 *
 * <p>{@link #recomputationCount()} is the test hook for that
 * guarantee: a second update with no changes must recompute zero
 * matrices.</p>
 */
public final class TransformSystem implements System {

    private List<Entity> orderCache = List.of();
    private Map<Long, Long> parentFingerprint = Map.of();
    private int recomputationCount;

    /** How many world matrices have been recomputed since this system was created. */
    public int recomputationCount() {
        return recomputationCount;
    }

    @Override
    public void update(Scene scene, float deltaTime) {
        List<Entity> order = parentBeforeChildOrder(scene);
        Set<Long> recomputedThisFrame = new HashSet<>();
        for (Entity entity : order) {
            Transform transform = scene.getComponent(entity, Transform.class);
            if (transform == null) {
                continue;
            }
            Parent parent = scene.getComponent(entity, Parent.class);
            boolean parentRecomputed = parent != null && recomputedThisFrame.contains(parent.parentEntityId());
            if (!transform.isDirty() && !parentRecomputed) {
                continue;
            }
            Mat4 local = Mat4.compose(transform.position(), transform.rotationEulerDegrees(), transform.scale());
            Mat4 world = local;
            if (parent != null) {
                Entity parentEntity = scene.getEntity(parent.parentEntityId());
                if (parentEntity != null) {
                    Transform parentTransform = scene.getComponent(parentEntity, Transform.class);
                    if (parentTransform != null) {
                        world = parentTransform.worldMatrix().multiply(local);
                    }
                }
            }
            transform.setWorldMatrix(world);
            recomputedThisFrame.add(entity.id);
            recomputationCount++;
        }
    }

    /**
     * Entities with a {@link Transform}, parents before children.
     * Recomputed only when the hierarchy fingerprint changes;
     * otherwise the cached order is reused.
     */
    private List<Entity> parentBeforeChildOrder(Scene scene) {
        Map<Long, Long> fingerprint = new HashMap<>();
        List<Entity> withTransform = scene.entitiesWith(Transform.class);
        for (Entity entity : withTransform) {
            Parent parent = scene.getComponent(entity, Parent.class);
            fingerprint.put(entity.id, parent == null ? -1L : parent.parentEntityId());
        }
        if (fingerprint.equals(parentFingerprint)) {
            return orderCache;
        }
        parentFingerprint = fingerprint;
        orderCache = topologicalOrder(scene, withTransform);
        return orderCache;
    }

    /**
     * Parent-before-child order by depth (Kahn's algorithm). A
     * parent cycle — which the serializer rejects in files, but
     * which can be built by hand in code — fails fast naming the
     * entity, rather than looping forever.
     */
    private static List<Entity> topologicalOrder(Scene scene, List<Entity> withTransform) {
        Map<Long, Entity> byId = new HashMap<>();
        Map<Long, Integer> remainingParents = new HashMap<>();
        Map<Long, List<Entity>> children = new HashMap<>();
        for (Entity entity : withTransform) {
            byId.put(entity.id, entity);
            remainingParents.put(entity.id, 0);
            children.put(entity.id, new ArrayList<>());
        }
        for (Entity entity : withTransform) {
            Parent parent = scene.getComponent(entity, Parent.class);
            if (parent != null && byId.containsKey(parent.parentEntityId())) {
                remainingParents.put(entity.id, 1);
                children.get(parent.parentEntityId()).add(entity);
            }
        }
        ArrayDeque<Entity> ready = new ArrayDeque<>();
        for (Entity entity : withTransform) {
            if (remainingParents.get(entity.id) == 0) {
                ready.add(entity);
            }
        }
        List<Entity> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            Entity entity = ready.removeFirst();
            order.add(entity);
            for (Entity child : children.get(entity.id)) {
                if (remainingParents.merge(child.id, -1, Integer::sum) == 0) {
                    ready.add(child);
                }
            }
        }
        if (order.size() != withTransform.size()) {
            for (Entity entity : withTransform) {
                if (!order.contains(entity)) {
                    throw new IllegalStateException("Parent cycle involving entity '"
                            + scene.nameOf(entity) + "' (id " + entity.id + ")");
                }
            }
        }
        return order;
    }
}

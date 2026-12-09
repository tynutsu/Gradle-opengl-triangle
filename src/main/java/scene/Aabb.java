package scene;

import java.util.Objects;

/**
 * An axis-aligned bounding box, for ray tests that do not need a
 * mesh: the third-person wall pull-in (Chapter 15 §15.5) tests
 * the ray from the player's head to the desired camera position
 * against the scene's occluder boxes, and the interaction
 * raycast will use the same test once the physics raycast
 * (Chapter 09) exists.
 */
public record Aabb(Vec3 min, Vec3 max) {

    public Aabb {
        Objects.requireNonNull(min, "min");
        Objects.requireNonNull(max, "max");
    }

    /**
     * The distance along the ray to the box entry, or null for a
     * miss. The slab test from the editor picker, moved to the
     * value both callers need: a ray starting inside the box
     * hits at distance 0, and a ray pointing away misses.
     */
    public Float hitDistance(Ray ray) {
        float tMin = 0;
        float tMax = Float.MAX_VALUE;
        float[] origin = {ray.origin().x(), ray.origin().y(), ray.origin().z()};
        float[] direction = {ray.direction().x(), ray.direction().y(), ray.direction().z()};
        float[] minValues = {min.x(), min.y(), min.z()};
        float[] maxValues = {max.x(), max.y(), max.z()};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(direction[axis]) < 1e-8f) {
                if (origin[axis] < minValues[axis] || origin[axis] > maxValues[axis]) {
                    return null;
                }
                continue;
            }
            float t1 = (minValues[axis] - origin[axis]) / direction[axis];
            float t2 = (maxValues[axis] - origin[axis]) / direction[axis];
            float near = Math.min(t1, t2);
            float far = Math.max(t1, t2);
            tMin = Math.max(tMin, near);
            tMax = Math.min(tMax, far);
            if (tMin > tMax) {
                return null;
            }
        }
        return tMin;
    }
}

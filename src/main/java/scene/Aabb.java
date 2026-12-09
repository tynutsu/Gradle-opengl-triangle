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

    /**
     * A copy grown by {@code metres} on every side (the
     * cutaway hysteresis, Chapter 15 §15.6: a faded wall
     * stays faded until the ray misses even the grown box).
     */
    public Aabb expand(float metres) {
        return new Aabb(
                new Vec3(min.x() - metres, min.y() - metres, min.z() - metres),
                new Vec3(max.x() + metres, max.y() + metres, max.z() + metres));
    }

    /**
     * The unit cube [-0.5, 0.5]^3 run through a world matrix,
     * as a world-space box: the occluder approximation for a
     * mesh entity (the third-person wall pull-in and the
     * cutaway both use it — the exact mesh bounds live in the
     * renderer's mesh cache, and the physics raycast of
     * Chapter 09 replaces this approximation).
     */
    public static Aabb fromWorldUnitCube(Mat4 world) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 point = new Vec3(
                    (corner & 1) == 0 ? -0.5f : 0.5f,
                    (corner & 2) == 0 ? -0.5f : 0.5f,
                    (corner & 4) == 0 ? -0.5f : 0.5f);
            Vec3 worldPoint = world.transformPoint(point);
            minX = Math.min(minX, worldPoint.x());
            minY = Math.min(minY, worldPoint.y());
            minZ = Math.min(minZ, worldPoint.z());
            maxX = Math.max(maxX, worldPoint.x());
            maxY = Math.max(maxY, worldPoint.y());
            maxZ = Math.max(maxZ, worldPoint.z());
        }
        return new Aabb(new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ));
    }
}

package renderEngine;

import scene.Mat4;
import scene.Vec3;

/** Six normalized planes extracted from a camera view-projection matrix. */
final class Frustum {

    private record Plane(float x, float y, float z, float d) {
        float distance(Vec3 point) {
            return x * point.x() + y * point.y() + z * point.z() + d;
        }
    }

    private final Plane[] planes;

    private Frustum(Plane[] planes) {
        this.planes = planes;
    }

    static Frustum from(Mat4 viewProjection) {
        float[] m = viewProjection.toArray();
        return new Frustum(new Plane[]{
                plane(m, 3, 0, 1),
                plane(m, 3, 0, -1),
                plane(m, 3, 1, 1),
                plane(m, 3, 1, -1),
                plane(m, 3, 2, 1),
                plane(m, 3, 2, -1)
        });
    }

    private static Plane plane(float[] m, int rowA, int rowB, int sign) {
        float x = m[rowA] + sign * m[rowB];
        float y = m[4 + rowA] + sign * m[4 + rowB];
        float z = m[8 + rowA] + sign * m[8 + rowB];
        float d = m[12 + rowA] + sign * m[12 + rowB];
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        return new Plane(x / length, y / length, z / length, d / length);
    }

    boolean intersects(Mesh.Bounds localBounds, Mat4 model) {
        Vec3 min = localBounds.min();
        Vec3 max = localBounds.max();
        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 local = new Vec3(
                    (corner & 1) == 0 ? min.x() : max.x(),
                    (corner & 2) == 0 ? min.y() : max.y(),
                    (corner & 4) == 0 ? min.z() : max.z());
            Vec3 world = model.transformPoint(local);
            minX = Math.min(minX, world.x());
            minY = Math.min(minY, world.y());
            minZ = Math.min(minZ, world.z());
            maxX = Math.max(maxX, world.x());
            maxY = Math.max(maxY, world.y());
            maxZ = Math.max(maxZ, world.z());
        }
        for (Plane plane : planes) {
            Vec3 positive = new Vec3(
                    plane.x() >= 0 ? maxX : minX,
                    plane.y() >= 0 ? maxY : minY,
                    plane.z() >= 0 ? maxZ : minZ);
            if (plane.distance(positive) < 0) {
                return false;
            }
        }
        return true;
    }
}

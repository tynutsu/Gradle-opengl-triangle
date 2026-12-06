package editor;

import renderEngine.Mesh;
import renderEngine.MeshCache;
import scene.Entity;
import scene.Mat4;
import scene.MeshRenderer;
import scene.Scene;
import scene.Transform;
import scene.Vec3;
import ui.minimal.UiRect;

/**
 * Viewport picking (Chapter 04 §4.3): click an entity to select
 * it (raycast against mesh bounding boxes), click empty space to
 * deselect. The ray comes from the editor camera and the mouse
 * position in the viewport; the hit test is against each
 * mesh-bearing entity's world-space bounds - the eight local
 * corners transformed by the world matrix - and the closest hit
 * wins. Pure math, no GL.
 */
public final class EditorPicker {

    /** A ray: an origin and a normalised direction. */
    public record Ray(Vec3 origin, Vec3 direction) {
    }

    private EditorPicker() {
    }

    /**
     * The ray through a viewport pixel. {@code mouseX}/{@code mouseY}
     * are window pixels (y-down); {@code viewport} is the viewport
     * region in the same space. Perspective cameras cast a ray from
     * the camera position through the pixel; orthographic cameras
     * cast a parallel ray from the pixel's point on the view plane.
     */
    public static Ray rayFromMouse(float mouseX, float mouseY, UiRect viewport, EditorCamera camera) {
        float ndcX = 2 * (mouseX - viewport.x()) / viewport.width() - 1;
        float ndcY = 1 - 2 * (mouseY - viewport.y()) / viewport.height();
        if (camera.orthographic()) {
            float halfHeight = camera.orthoHalfHeight();
            float aspect = viewport.width() / viewport.height();
            Vec3 origin = camera.position()
                    .add(camera.right().multiply(ndcX * halfHeight * aspect))
                    .add(camera.up().multiply(ndcY * halfHeight));
            return new Ray(origin, camera.forward());
        }
        float halfFov = (float) Math.toRadians(EditorCamera.FOV_DEGREES / 2);
        float aspect = viewport.width() / viewport.height();
        Vec3 direction = camera.forward()
                .add(camera.right().multiply(ndcX * (float) Math.tan(halfFov) * aspect))
                .add(camera.up().multiply(ndcY * (float) Math.tan(halfFov)))
                .normalised();
        return new Ray(camera.position(), direction);
    }

    /**
     * The closest mesh-bearing entity the ray hits, or null.
     * Entities without a mesh (empties, lights, cameras) are not
     * pickable by ray - select them in the outliner. An unknown
     * mesh id tests against the magenta cube's bounds, the same
     * fallback the renderer draws.
     */
    public static Entity pick(Scene scene, Ray ray) {
        Entity closest = null;
        float closestT = Float.MAX_VALUE;
        for (Entity entity : scene.entitiesWith(MeshRenderer.class, Transform.class)) {
            MeshRenderer meshRenderer = scene.getComponent(entity, MeshRenderer.class);
            if (!meshRenderer.visible()) {
                continue;
            }
            Mesh mesh = MeshCache.meshFor(meshRenderer.meshAssetId());
            if (mesh == null) {
                mesh = Mesh.cube();
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            Mesh.Bounds world = worldBounds(mesh.bounds(), transform.worldMatrix());
            Float t = rayBounds(ray, world);
            if (t != null && t < closestT) {
                closestT = t;
                closest = entity;
            }
        }
        return closest;
    }

    /** The world-space bounds of an entity's mesh (for picking and for F focus). */
    public static Mesh.Bounds worldBounds(Entity entity, Scene scene) {
        MeshRenderer meshRenderer = scene.getComponent(entity, MeshRenderer.class);
        Transform transform = scene.getComponent(entity, Transform.class);
        if (meshRenderer == null || transform == null) {
            return null;
        }
        Mesh mesh = MeshCache.meshFor(meshRenderer.meshAssetId());
        if (mesh == null) {
            mesh = Mesh.cube();
        }
        return worldBounds(mesh.bounds(), transform.worldMatrix());
    }

    /** The local bounds transformed into world space (all eight corners). */
    static Mesh.Bounds worldBounds(Mesh.Bounds local, Mat4 world) {
        Vec3 min = local.min();
        Vec3 max = local.max();
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 point = new Vec3(
                    (corner & 1) == 0 ? min.x() : max.x(),
                    (corner & 2) == 0 ? min.y() : max.y(),
                    (corner & 4) == 0 ? min.z() : max.z());
            Vec3 worldPoint = world.transformPoint(point);
            minX = Math.min(minX, worldPoint.x());
            minY = Math.min(minY, worldPoint.y());
            minZ = Math.min(minZ, worldPoint.z());
            maxX = Math.max(maxX, worldPoint.x());
            maxY = Math.max(maxY, worldPoint.y());
            maxZ = Math.max(maxZ, worldPoint.z());
        }
        return new Mesh.Bounds(new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ));
    }

    /** Slab test: the distance along the ray to the box, or null for a miss. */
    static Float rayBounds(Ray ray, Mesh.Bounds bounds) {
        float tMin = 0;
        float tMax = Float.MAX_VALUE;
        float[] origin = {ray.origin().x(), ray.origin().y(), ray.origin().z()};
        float[] direction = {ray.direction().x(), ray.direction().y(), ray.direction().z()};
        float[] min = {bounds.min().x(), bounds.min().y(), bounds.min().z()};
        float[] max = {bounds.max().x(), bounds.max().y(), bounds.max().z()};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(direction[axis]) < 1e-8f) {
                if (origin[axis] < min[axis] || origin[axis] > max[axis]) {
                    return null;
                }
                continue;
            }
            float t1 = (min[axis] - origin[axis]) / direction[axis];
            float t2 = (max[axis] - origin[axis]) / direction[axis];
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

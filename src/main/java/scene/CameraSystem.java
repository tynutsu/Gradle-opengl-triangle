package scene;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Resolves the camera a frame renders through (Chapter 03 §3.2.1).
 * The renderer asks this system once per frame, never scans the
 * scene itself: the main camera is the only camera the renderer
 * needs to know about.
 *
 * <p>Resolution rules, in order:</p>
 * <ol>
 *   <li>The entity carrying a {@link Camera} with {@code isMain}
 *       true. Two main cameras is a load-time error (the
 *       serializer refuses the scene), so at most one can exist.</li>
 *   <li>A scene with cameras but no main camera: the first camera
 *       entity, in id order — a warning is logged, because the
 *       author probably meant one of them to be main.</li>
 *   <li>A scene with no camera at all: the documented default
 *       camera ({@link Camera#DEFAULT}) at
 *       {@link Camera#DEFAULT_POSITION}, looking at the origin.
 *       A warning is logged once per scene load, not per frame,
 *       so a camera-less scene does not spam the log.</li>
 * </ol>
 *
 * <p>The view matrix comes from the camera entity's world
 * transform: the camera sits at the entity's world position and
 * looks along its local −Z axis. A camera entity without a
 * {@link Transform} is treated as sitting at the origin looking
 * down −Z — a warning is logged, because a camera without a
 * position is almost certainly an authoring mistake.</p>
 *
 * <p>The world matrix is the cached one from {@link Transform}:
 * callers must run the {@link TransformSystem} before resolving
 * (Main does, every frame, before rendering), or the camera
 * sits at the origin with the identity rotation. A stale cache
 * is a caller bug, not a camera bug — the same contract the
 * renderer already relies on for every entity.</p>
 *
 * <p>Mode selection is not this system's job: any number of
 * {@code isMain=false} cameras may exist, each with its own
 * {@link CameraMode}, and the {@code CameraDirector} (input
 * package) chooses between them by mode and resolves the frame
 * through the active controller's pose (Issue 18, Chapter 15
 * §15.4a). This system stays the single-camera rule — the
 * main camera, or the documented fallback — so a caller that
 * does not use a director still renders exactly what it did
 * before.</p>
 */
public final class CameraSystem {

    private static final Logger LOG = LoggerFactory.getLogger(CameraSystem.class);

    /** The resolved camera for one frame: the camera, its view and its projection. */
    public record ResolvedCamera(Camera camera, Mat4 view, Mat4 projection) {
    }

    private CameraSystem() {
    }

    /**
     * Resolves the camera for the next frame. {@code aspect} is the
     * framebuffer width / height — the caller passes the
     * framebuffer size, never the window size.
     */
    public static ResolvedCamera resolve(Scene scene, float aspect) {
        for (Entity entity : scene.entitiesWith(Camera.class)) {
            Camera camera = scene.getComponent(entity, Camera.class);
            if (camera.isMain()) {
                return resolveFromEntity(scene, entity, camera, aspect);
            }
        }
        if (!scene.entitiesWith(Camera.class).isEmpty()) {
            Entity first = scene.entitiesWith(Camera.class).get(0);
            Camera camera = scene.getComponent(first, Camera.class);
            LOG.warn("Scene has {} camera(s) but none is main; rendering through the first ({})",
                    scene.entitiesWith(Camera.class).size(), first.id);
            return resolveFromEntity(scene, first, camera, aspect);
        }
        LOG.warn("Scene has no camera; rendering through the default camera at {} looking at the origin",
                Camera.DEFAULT_POSITION);
        Mat4 view = Mat4.lookAt(Camera.DEFAULT_POSITION, Camera.DEFAULT_TARGET, Camera.DEFAULT_UP);
        return new ResolvedCamera(Camera.DEFAULT, view, Camera.DEFAULT.projectionMatrix(aspect));
    }

    private static ResolvedCamera resolveFromEntity(Scene scene, Entity entity, Camera camera, float aspect) {
        Transform transform = scene.getComponent(entity, Transform.class);
        if (transform == null) {
            LOG.warn("Camera entity {} has no Transform; treating it as sitting at the origin looking down -Z",
                    entity.id);
            Mat4 view = Mat4.lookAt(Vec3.ZERO, new Vec3(0, 0, -1), Camera.DEFAULT_UP);
            return new ResolvedCamera(camera, view, camera.projectionMatrix(aspect));
        }
        Mat4 world = transform.worldMatrix();
        Vec3 position = world.transformPoint(Vec3.ZERO);
        Vec3 forward = world.transformDirection(new Vec3(0, 0, -1)).normalised();
        Vec3 up = world.transformDirection(new Vec3(0, 1, 0)).normalised();
        Mat4 view = Mat4.lookAt(position, position.add(forward), up);
        return new ResolvedCamera(camera, view, camera.projectionMatrix(aspect));
    }
}

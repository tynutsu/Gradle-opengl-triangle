package input;

import scene.Aabb;
import scene.CameraPose;
import scene.Mat4;
import scene.MeshRenderer;
import scene.Ray;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The third-person controller (Chapter 15 §15.5): perspective,
 * the camera behind and above the player, looking at the
 * player's head, with a shoulder offset and wall pull-in.
 *
 * <p>Movement is the first-person movement model, shared with
 * {@link FirstPersonCameraController}: the character turns with
 * the camera (mouse look turns the player, WASD moves relative
 * to that facing). A decoupled character/camera yaw model is a
 * later refinement if a game needs it — this issue's contract
 * is the camera placement, not a new movement model (ADR 0017).
 * The wheel zooms the camera distance, 2–8 m.
 *
 * <p>Wall pull-in: a ray from the player's head toward the
 * desired camera position is tested against the scene's
 * occluder boxes; the nearest hit pulls the camera in to just
 * in front of the wall, never closer than {@link #MIN_PLAYER_DISTANCE}
 * to the player. The occluders are the mesh entities' bounds
 * approximated as their transform's unit cube (the exact mesh
 * bounds need the renderer's mesh cache, and the physics
 * raycast of Chapter 09 replaces this approximation — ADR 0017).
 */
public final class ThirdPersonCameraController implements CameraController {

    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** The default camera distance in metres. */
    public static final float DEFAULT_DISTANCE = 4.0f;
    /** The closest the wheel may bring the camera, in metres (Chapter 15 §15.7: 2–8 m). */
    public static final float MIN_DISTANCE = 2.0f;
    /** The farthest the wheel may take the camera, in metres. */
    public static final float MAX_DISTANCE = 8.0f;
    /** The closest the camera may ever sit to the player, in metres (Chapter 15 §15.5). */
    public static final float MIN_PLAYER_DISTANCE = 0.5f;
    /** How far above the player's head the camera sits, in metres. */
    public static final float HEIGHT_ABOVE_HEAD = 0.8f;
    /** The lateral shoulder offset, in metres (to the player's right). */
    public static final float SHOULDER_OFFSET = 0.5f;
    /** How far the camera pulls in front of a wall it would otherwise sit behind, in metres. */
    public static final float WALL_MARGIN = 0.1f;
    /** Zoom per wheel notch: the distance multiplies by this. */
    public static final float ZOOM_PER_NOTCH = 0.9f;

    private final PlayerController player;
    private float distance = DEFAULT_DISTANCE;
    private List<Aabb> occluders = List.of();

    public ThirdPersonCameraController(PlayerController player) {
        this.player = player;
    }

    /** The camera distance in metres (2–8). */
    public float distance() {
        return distance;
    }

    /** Sets the camera distance, clamped to 2–8 m. */
    public void setDistance(float distance) {
        this.distance = Math.min(MAX_DISTANCE, Math.max(MIN_DISTANCE, distance));
    }

    /** The occluder boxes the pull-in tests against (from {@link #occludersFromScene}). */
    public void setOccluders(List<Aabb> occluders) {
        this.occluders = List.copyOf(occluders);
    }

    @Override
    public void updateLook(InputManager input, float dtSeconds) {
        player.updateLook(input.lookDelta());
    }

    @Override
    public void updateMovement(InputManager input, float dtSeconds, Scene scene) {
        player.updateMovement(input, dtSeconds, scene);
        if (input.scrollDelta() != 0) {
            setDistance(distance * (float) Math.pow(ZOOM_PER_NOTCH, input.scrollDelta()));
        }
        if (scene != null) {
            setOccluders(occludersFromScene(scene));
        }
    }

    @Override
    public CameraPose pose() {
        Vec3 head = player.position();
        Vec3 back = new Vec3((float) Math.sin(player.yawRadians()), 0,
                (float) Math.cos(player.yawRadians()));
        Vec3 desired = head.add(back.multiply(distance))
                .add(new Vec3(0, HEIGHT_ABOVE_HEAD, 0))
                .add(player.right().multiply(SHOULDER_OFFSET));
        float pulled = pullInDistance(head, desired);
        Vec3 offset = desired.subtract(head);
        Vec3 position = head.add(offset.normalised().multiply(pulled));
        Vec3 forward = head.subtract(position).normalised();
        return new CameraPose(position, forward, UP);
    }

    /**
     * The pull-in distance from the head toward the desired
     * camera position: the full distance when nothing is in
     * the way, the nearest wall hit minus the margin when
     * something is, never less than the minimum player
     * distance. The ray starts at the head, so the player's
     * own body (which has no mesh) can never pull the camera
     * in.
     */
    float pullInDistance(Vec3 head, Vec3 desired) {
        Vec3 offset = desired.subtract(head);
        float full = (float) Math.sqrt(offset.dot(offset));
        if (full <= 0) {
            return MIN_PLAYER_DISTANCE;
        }
        Ray ray = new Ray(head, offset);
        float pulled = full;
        for (Aabb occluder : occluders) {
            Float hit = occluder.hitDistance(ray);
            if (hit != null && hit < pulled) {
                pulled = Math.max(MIN_PLAYER_DISTANCE, hit - WALL_MARGIN);
            }
        }
        return pulled;
    }

    /**
     * The occluder boxes for a scene: every visible mesh
     * entity, approximated as its transform's unit cube run
     * through its world matrix. The approximation is deliberate
     * (see the class note): the exact mesh bounds live in the
     * renderer's mesh cache, which this package must not import.
     * Callers must run the {@link scene.TransformSystem} before
     * this, or the world matrices are stale (Main does, every
     * frame, before rendering).
     */
    public static List<Aabb> occludersFromScene(Scene scene) {
        List<Aabb> occluders = new ArrayList<>();
        for (var entity : scene.entitiesWith(MeshRenderer.class, Transform.class)) {
            MeshRenderer renderer = scene.getComponent(entity, MeshRenderer.class);
            if (renderer == null || !renderer.visible()) {
                continue;
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            if (transform == null) {
                continue;
            }
            occluders.add(worldUnitCube(transform.worldMatrix()));
        }
        return occluders;
    }

    /** The unit cube [-0.5, 0.5]^3 run through a world matrix, as a world-space box. */
    static Aabb worldUnitCube(Mat4 world) {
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

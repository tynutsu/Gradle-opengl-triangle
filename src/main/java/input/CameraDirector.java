package input;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import scene.Camera;
import scene.CameraMode;
import scene.CameraPose;
import scene.CameraSystem;
import scene.CutawaySystem;
import scene.Entity;
import scene.Mat4;
import scene.Ray;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import java.util.Objects;

/**
 * The camera director (Chapter 15 §15.2): the runtime that owns
 * the active camera controller and the transitions between
 * modes. Switching modes never recreates the camera entity and
 * never reloads the scene — it swaps the controller and blends
 * the pose over the transition time (default 0.8 s, eased),
 * because a hard cut on a mode switch feels like a bug.
 *
 * <p>Rules, in order:</p>
 * <ul>
 *   <li>The mode is a property of the camera entity in the
 *       scene ({@link Camera#mode()}), so a level can start in
 *       any mode: the director's initial mode is the main
 *       camera's mode, first-person when there is no main
 *       camera.</li>
 *   <li>During a transition, input is ignored for movement
 *       (Chapter 15 §15.4a): the active controller gets look
 *       input only, and the pose interpolates from the frozen
 *       blend start to the live target pose. The player cannot
 *       move mid-blend — and because the blend interpolates
 *       poses, never entity transforms, it cannot lose the
 *       player either.</li>
 *   <li>If the target (the player entity) is destroyed, the
 *       director falls back to FREE: the spectator camera
 *       starts exactly where the view was, so the fall is a
 *       freeze of the view, not a jump to a default.</li>
 *   <li>The director chooses between the scene's cameras by
 *       mode for the projection ({@link #cameraForMode}): the
 *       camera entity whose mode matches, else the main camera,
 *       else the first camera, else the documented default.
 *       Exactly one camera may be main; any number of
 *       {@code isMain=false} cameras may exist (Chapter 03
 *       §3.2.1, clarified in Issue 18).</li>
 * </ul>
 *
 * <p>The director does not write entity transforms for the
 * third-person or free views: the player controller keeps
 * writing the player pose to the drive entity (so the scene,
 * the audio listener and the editor's Play mode all keep
 * seeing the player where the player is), and the rendered
 * camera comes from {@link #resolvedCamera(float)}, which Main
 * passes to the renderer's camera overload. First-person is
 * the same view either way — the controller's pose is the eye.
 * Isometric and top-down are the same, except the projection
 * is orthographic: the resolved camera carries the ortho
 * controller's live zoom, not the scene file's ortho size.
 * The {@code Camera.setMode} Lua binding is owned by Issue 24
 * (GitHub #29): this issue defines the Java API only.</p>
 *
 * <p>The director also owns the cutaway (Chapter 15 §15.6):
 * in isometric and top-down it updates the
 * {@link CutawaySystem} once per frame from the current pose
 * and focus, and the renderer reads the opacities from it —
 * roofs between the camera and the focus hide, walls between
 * the camera and the player fade to 30%. In the other modes
 * the cutaway is inactive and every opacity fades back to
 * fully visible.</p>
 */
public final class CameraDirector {

    private static final Logger LOG = LoggerFactory.getLogger(CameraDirector.class);

    /** The default transition time in seconds (Chapter 15 §15.2: 0.8 s, ease-in-out). */
    public static final float TRANSITION_SECONDS = 0.8f;

    private final PlayerController player;
    private final FirstPersonCameraController firstPerson;
    private final ThirdPersonCameraController thirdPerson;
    private final FreeCameraController free;
    private final IsometricCameraController isometric;
    private final TopDownCameraController topDown;
    private final CutawaySystem cutaway = new CutawaySystem();

    private Scene scene;
    private Entity target;
    private CameraMode mode = CameraMode.FIRST_PERSON;
    private CameraMode initialMode = CameraMode.FIRST_PERSON;
    private boolean blending;
    private CameraPose blendFrom;
    private float blendElapsedSeconds;
    private float blendDurationSeconds;

    public CameraDirector(PlayerController player) {
        this.player = Objects.requireNonNull(player, "player");
        this.firstPerson = new FirstPersonCameraController(player);
        this.thirdPerson = new ThirdPersonCameraController(player);
        this.free = new FreeCameraController();
        this.isometric = new IsometricCameraController(player);
        this.topDown = new TopDownCameraController(player);
    }

    /** The player controller this director drives. */
    public PlayerController playerController() {
        return player;
    }

    /** The first-person controller (head bob and the interaction ray live here). */
    public FirstPersonCameraController firstPerson() {
        return firstPerson;
    }

    /** The third-person controller (distance, shoulder offset, wall pull-in). */
    public ThirdPersonCameraController thirdPerson() {
        return thirdPerson;
    }

    /** The free controller (spectator fly state). */
    public FreeCameraController free() {
        return free;
    }

    /** The isometric controller (orthographic, yaw 45°, pitch 35.264° / 26.565°). */
    public IsometricCameraController isometric() {
        return isometric;
    }

    /** The top-down controller (orthographic, pitch 90°). */
    public TopDownCameraController topDown() {
        return topDown;
    }

    /** The cutaway system (Chapter 15 §15.6): the renderer reads the opacities from it. */
    public CutawaySystem cutaway() {
        return cutaway;
    }

    /**
     * The viewport size the orthographic controllers compute
     * the cursor NDC from (Main reports the framebuffer size,
     * once per frame). Until it is reported, the zoom centres
     * on the screen centre.
     */
    public void setViewportSize(float width, float height) {
        if (width > 0 && height > 0) {
            isometric.setViewportSize(width, height);
            topDown.setViewportSize(width, height);
        }
    }

    /** The current mode — the target mode while a transition is running. */
    public CameraMode mode() {
        return mode;
    }

    /** The mode the attached scene's main camera asked for at attach time. */
    public CameraMode initialMode() {
        return initialMode;
    }

    /** True while a transition is running (movement input is ignored then). */
    public boolean isBlending() {
        return blending;
    }

    /** True once a scene is attached (the director can resolve a camera). */
    public boolean isAttached() {
        return scene != null;
    }

    /** The entity the camera follows (the player), or null when there is none. */
    public Entity target() {
        return target;
    }

    /**
     * Attaches to a scene: the player controller attaches the
     * same way it always has (main camera, else first camera,
     * else the {@code PlayerStart} marker), and the initial
     * mode is the main camera's mode. Returns false — and the
     * director stays unattached — when the player controller
     * cannot attach; Main then renders through the scene's own
     * camera resolution instead.
     */
    public boolean attach(Scene scene) {
        Objects.requireNonNull(scene, "scene");
        blending = false;
        blendElapsedSeconds = 0;
        if (!player.attach(scene)) {
            this.scene = null;
            target = null;
            return false;
        }
        this.scene = scene;
        target = player.driveEntity();
        mode = initialMode(scene);
        initialMode = mode;
        initialiseOrthoFromScene(scene);
        if (mode == CameraMode.FREE) {
            free.spawnFrom(cameraEntityPose(scene));
        }
        if (mode == CameraMode.ISOMETRIC) {
            isometric.snapToPlayer();
        }
        if (mode == CameraMode.TOP_DOWN) {
            topDown.snapToPlayer();
        }
        return true;
    }

    /**
     * Switches mode instantly. Entering free mode spawns the
     * spectator camera at the current pose, so the view does
     * not jump; leaving it changes nothing about the player,
     * whose pose the player controller kept the whole time.
     */
    public void setMode(CameraMode mode) {
        transitionTo(mode, 0);
    }

    /** Switches mode over the default 0.8 s eased transition. */
    public void transitionTo(CameraMode mode) {
        transitionTo(mode, TRANSITION_SECONDS);
    }

    /**
     * Switches mode over a transition of {@code seconds} (0 is
     * an instant cut). A request for the mode already active
     * is a no-op; a request mid-blend restarts the blend from
     * the current (interpolated) pose, so a double-tap never
     * snaps the view.
     */
    public void transitionTo(CameraMode mode, float seconds) {
        Objects.requireNonNull(mode, "mode");
        if (!isAttached()) {
            return;
        }
        if (mode == this.mode && !blending) {
            return;
        }
        if (seconds <= 0) {
            if (mode == CameraMode.FREE) {
                free.spawnFrom(currentPose());
            }
            if (mode == CameraMode.ISOMETRIC) {
                isometric.snapToPlayer();
            }
            if (mode == CameraMode.TOP_DOWN) {
                topDown.snapToPlayer();
            }
            this.mode = mode;
            blending = false;
            return;
        }
        blendFrom = currentPose();
        if (mode == CameraMode.FREE) {
            free.spawnFrom(blendFrom);
        }
        if (mode == CameraMode.ISOMETRIC) {
            isometric.snapToPlayer();
        }
        if (mode == CameraMode.TOP_DOWN) {
            topDown.snapToPlayer();
        }
        this.mode = mode;
        blendDurationSeconds = seconds;
        blendElapsedSeconds = 0;
        blending = true;
    }

    /** Returns to the mode the attached scene's main camera asked for, instantly. */
    public void resetToInitialMode() {
        setMode(initialMode);
    }

    /**
     * One frame: look input always applies; movement input
     * applies only outside a blend. A destroyed target falls
     * back to FREE before any controller runs — the player
     * controller must never be asked to write a destroyed
     * entity, which the scene refuses.
     */
    public void update(InputManager input, float dtSeconds) {
        if (scene == null) {
            return;
        }
        if (mode != CameraMode.FREE && (target == null || scene.getEntity(target.id) == null)) {
            LOG.warn("Camera target was destroyed; falling back to FREE mode");
            free.spawnFrom(currentPose());
            mode = CameraMode.FREE;
            target = null;
            blending = false;
            updateCutaway(input, dtSeconds);
            return;
        }
        CameraController active = controllerFor(mode);
        active.updateLook(input, dtSeconds);
        if (blending) {
            blendElapsedSeconds += dtSeconds;
            if (blendElapsedSeconds >= blendDurationSeconds) {
                blending = false;
            }
        } else {
            active.updateMovement(input, dtSeconds, scene);
        }
        updateCutaway(input, dtSeconds);
    }

    /** The camera pose for this frame: the active controller's pose, blended while transitioning. */
    public CameraPose currentPose() {
        CameraPose targetPose = controllerFor(mode).pose();
        if (!blending) {
            return targetPose;
        }
        float t = Math.min(1, blendElapsedSeconds / blendDurationSeconds);
        float eased = t * t * (3 - 2 * t);
        return blendFrom.lerp(targetPose, eased);
    }

    /**
     * The camera to render this frame: the pose from
     * {@link #currentPose()} through the projection of the
     * camera entity for the active mode (see
     * {@link #cameraForMode}). In isometric and top-down the
     * projection is orthographic with the ortho controller's
     * live zoom — the wheel moves the zoom, so the scene
     * file's ortho size is only the starting point. A scene
     * with one camera plays every mode through it, so the
     * override also forces the projection orthographic when
     * the mode camera is a perspective main camera.
     * Unattached, the documented default camera renders — the
     * same view the scene's own resolution gives a camera-less
     * scene.
     */
    public CameraSystem.ResolvedCamera resolvedCamera(float aspect) {
        Camera camera = cameraForMode(mode);
        if (mode == CameraMode.ISOMETRIC || mode == CameraMode.TOP_DOWN) {
            OrthoCameraController ortho = mode == CameraMode.ISOMETRIC ? isometric : topDown;
            camera = new Camera(Camera.Projection.ORTHOGRAPHIC, camera.fovDegrees(),
                    ortho.orthoHalfHeight(), camera.near(), camera.far(), camera.isMain(), mode);
        }
        CameraPose pose = currentPose();
        return new CameraSystem.ResolvedCamera(camera, pose.viewMatrix(),
                camera.projectionMatrix(aspect));
    }

    /**
     * The interaction ray: from the current camera position,
     * through the screen centre (Chapter 15 §15.3). The centre
     * dot in the HUD is the interaction point in first- and
     * third-person; in free mode the ray is the spectator's
     * centre ray.
     */
    public Ray interactionRay() {
        CameraPose pose = currentPose();
        return new Ray(pose.position(), pose.forward());
    }

    /**
     * The camera entity for a mode: the entity whose camera
     * carries that mode, else the main camera, else the first
     * camera, else the documented default. The director
     * chooses between the scene's cameras; it never requires
     * a camera per mode — a scene with one camera plays every
     * mode through it.
     */
    public Camera cameraForMode(CameraMode mode) {
        if (scene != null) {
            for (Entity entity : scene.entitiesWith(Camera.class)) {
                Camera camera = scene.getComponent(entity, Camera.class);
                if (camera != null && camera.mode() == mode) {
                    return camera;
                }
            }
            for (Entity entity : scene.entitiesWith(Camera.class)) {
                Camera camera = scene.getComponent(entity, Camera.class);
                if (camera != null && camera.isMain()) {
                    return camera;
                }
            }
            if (!scene.entitiesWith(Camera.class).isEmpty()) {
                return scene.getComponent(scene.entitiesWith(Camera.class).get(0), Camera.class);
            }
        }
        return Camera.DEFAULT;
    }

    private CameraController controllerFor(CameraMode mode) {
        return switch (mode) {
            case FIRST_PERSON -> firstPerson;
            case THIRD_PERSON -> thirdPerson;
            case FREE -> free;
            case ISOMETRIC -> isometric;
            case TOP_DOWN -> topDown;
        };
    }

    /**
     * The cutaway's focus: the ortho controller's focus in
     * isometric and top-down, the player's floor position in
     * the other modes (where the cutaway is inactive and the
     * value does not matter).
     */
    private Vec3 cutawayFocus() {
        return switch (mode) {
            case ISOMETRIC -> isometric.focus();
            case TOP_DOWN -> topDown.focus();
            default -> {
                Vec3 eye = player.position();
                yield new Vec3(eye.x(), 0, eye.z());
            }
        };
    }

    /** One frame of cutaway (Chapter 15 §15.6): active only in isometric and top-down. */
    private void updateCutaway(InputManager input, float dtSeconds) {
        cutaway.update(scene, currentPose().position(), cutawayFocus(), player.position(),
                mode == CameraMode.ISOMETRIC || mode == CameraMode.TOP_DOWN, dtSeconds);
    }

    /**
     * The ortho controllers start at the zoom the scene's
     * mode cameras ask for (the worked example, Chapter 15
     * §15.8: a scene can carry its own isometric camera); a
     * mode with no camera in the scene starts at the
     * default 10 m.
     */
    private void initialiseOrthoFromScene(Scene scene) {
        for (Entity entity : scene.entitiesWith(Camera.class)) {
            Camera camera = scene.getComponent(entity, Camera.class);
            if (camera == null) {
                continue;
            }
            if (camera.mode() == CameraMode.ISOMETRIC) {
                isometric.setOrthoHalfHeight(camera.orthoHalfHeight());
            }
            if (camera.mode() == CameraMode.TOP_DOWN) {
                topDown.setOrthoHalfHeight(camera.orthoHalfHeight());
            }
        }
    }

    /** The mode the scene's main camera asks for, or first-person when there is none. */
    private static CameraMode initialMode(Scene scene) {
        for (Entity entity : scene.entitiesWith(Camera.class)) {
            Camera camera = scene.getComponent(entity, Camera.class);
            if (camera != null && camera.isMain()) {
                return camera.mode();
            }
        }
        return CameraMode.FIRST_PERSON;
    }

    /**
     * The main camera entity's pose from its local transform
     * (the drive entity is a root, so its local transform is
     * its world pose — the same rule the player controller
     * spawns by). No transform, or no camera at all, is the
     * documented default camera pose.
     */
    private static CameraPose cameraEntityPose(Scene scene) {
        for (Entity entity : scene.entitiesWith(Camera.class)) {
            Camera camera = scene.getComponent(entity, Camera.class);
            if (camera != null && camera.isMain()) {
                Transform transform = scene.getComponent(entity, Transform.class);
                if (transform == null) {
                    break;
                }
                Vec3 forward = Mat4.rotationYXZ(transform.rotationEulerDegrees())
                        .transformDirection(new Vec3(0, 0, -1)).normalised();
                return new CameraPose(transform.position(), forward, new Vec3(0, 1, 0));
            }
        }
        Vec3 forward = Camera.DEFAULT_TARGET.subtract(Camera.DEFAULT_POSITION).normalised();
        return new CameraPose(Camera.DEFAULT_POSITION, forward, Camera.DEFAULT_UP);
    }
}

package input;

import scene.CameraPose;
import scene.Scene;
import scene.Vec3;

import java.util.Objects;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;

/**
 * The shared orthographic camera (Chapter 15 §15.4/§15.5):
 * isometric and top-down are the same machine with a different
 * pitch — a fixed-angle orthographic view that orbits a focus
 * point on the floor, pans with WASD, zooms with the wheel
 * (centred on the cursor's ground point) and rotates in 90°
 * steps on Q/E. The subclasses supply only the pitch, the
 * base yaw and the up vector.
 *
 * <p>Movement is the camera's, not the player's: WASD pans the
 * focus (the player walks by click-to-move, Issue 19's
 * deferred part — ADR 0018), and the focus follows the
 * player with a dead zone and a look-ahead, so the camera
 * does not jitter on small movements and the player is not
 * always dead-centre. The mouse never turns this camera: the
 * yaw is fixed apart from the Q/E steps.</p>
 *
 * <p>The focus always sits on the floor (y = 0) and the camera
 * sits {@link #CAMERA_DISTANCE_METRES} back along the view
 * direction: the distance is irrelevant to an orthographic
 * picture but matters for culling and shadows. Q/E rotation
 * is a look action, so it stays live mid-blend; pan and zoom
 * are movement, so the director skips them while blending
 * (Chapter 15 §15.4a).</p>
 */
abstract class OrthoCameraController implements CameraController {

    private static final Vec3 WORLD_UP = new Vec3(0, 1, 0);

    /**
     * The camera's distance from the focus in metres
     * (Chapter 15 §15.4): irrelevant to an orthographic
     * picture, but the engine places it at a fixed 50 m
     * along the view direction for culling and shadows.
     */
    public static final float CAMERA_DISTANCE_METRES = 50.0f;
    /** The default orthographic half-height in metres (Chapter 15 §15.4: the visible height of the hall at the default zoom). */
    public static final float DEFAULT_ORTHO_HALF_HEIGHT = 10.0f;
    /** The closest the wheel may bring the view, in metres (Chapter 15 §15.4: ortho size 4–30 m). */
    public static final float MIN_ORTHO_HALF_HEIGHT = 4.0f;
    /** The farthest the wheel may take the view, in metres. */
    public static final float MAX_ORTHO_HALF_HEIGHT = 30.0f;
    /** Zoom per wheel notch: the ortho size multiplies by this (the third-person wheel's factor). */
    public static final float ZOOM_PER_NOTCH = 0.9f;
    /** The dead zone around the focus, in metres: the camera does not follow the player inside it (Chapter 15 §15.4). */
    public static final float FOLLOW_DEAD_ZONE_METRES = 1.0f;
    /** Look-ahead: the focus leads the player by this far, in the movement direction (Chapter 15 §15.4). */
    public static final float FOLLOW_LOOK_AHEAD_METRES = 1.0f;
    /** How fast the focus closes on the player once outside the dead zone, per second (exponential). */
    public static final float FOLLOW_RATE_PER_SECOND = 5.0f;
    /** Pan speed in metres per second (WASD / arrows). The plan names no number; 8 m/s is the tunable. */
    public static final float PAN_METRES_PER_SECOND = 8.0f;
    /** Rotation animation time between 90° steps (Chapter 15 §15.4: a smooth 0.5 s rotation). */
    public static final float ROTATION_ANIMATION_SECONDS = 0.5f;

    private final PlayerController player;
    private Vec3 focus = Vec3.ZERO;
    private float orthoHalfHeight = DEFAULT_ORTHO_HALF_HEIGHT;
    private int yawSteps;
    private float yawAnimationFrom;
    private float yawAnimationTo;
    private float yawAnimationElapsedSeconds = ROTATION_ANIMATION_SECONDS;
    private boolean yawAnimating;
    private Vec3 lastPlayerFloor;
    private Vec3 lookAheadDirection = Vec3.ZERO;
    /**
     * Whether the follow is engaged: the 1 m dead zone gates
     * engagement (the follow does not start until the player
     * is beyond it), not the chase itself — once engaged the
     * focus closes on the look-ahead point until the player
     * stops, so the exponential lag, not the dead zone, sets
     * the steady state. The flag drops when the player stops
     * moving, so a small step after standing still does not
     * pull a panned camera back.
     */
    private boolean followEngaged;
    private float viewportWidth = 1280;
    private float viewportHeight = 720;

    protected OrthoCameraController(PlayerController player) {
        this.player = Objects.requireNonNull(player, "player");
    }

    /** The pitch in radians: the fixed angle of this mode (35.264° / 26.565° isometric, 90° top-down). */
    protected abstract float pitchRadians();

    /** The base yaw in radians before Q/E steps (45° isometric, 0° top-down). */
    protected abstract float baseYawRadians();

    /**
     * The up vector for the pose at a yaw. Isometric uses
     * world up at every yaw; top-down uses the yaw-rotated
     * (0, 0, -1), because world up is parallel to a
     * straight-down view and the up must turn with the yaw
     * or Q/E would do nothing visible.
     */
    protected abstract Vec3 up(float yawRadians);

    /** The ground point the camera looks at. */
    public Vec3 focus() {
        return focus;
    }

    /** The orthographic half-height in metres (4–30). */
    public float orthoHalfHeight() {
        return orthoHalfHeight;
    }

    /** Sets the orthographic half-height, clamped to 4–30 m. */
    public void setOrthoHalfHeight(float orthoHalfHeight) {
        this.orthoHalfHeight = Math.min(MAX_ORTHO_HALF_HEIGHT,
                Math.max(MIN_ORTHO_HALF_HEIGHT, orthoHalfHeight));
    }

    /** The Q/E rotation steps taken (0–3): the yaw is the base yaw plus this many 90° steps. */
    public int yawSteps() {
        return yawSteps;
    }

    /** The current yaw in radians, mid-animation included. */
    public float yawRadians() {
        if (!yawAnimating) {
            return baseYawRadians() + yawSteps * (float) Math.PI / 2;
        }
        float t = Math.min(1, yawAnimationElapsedSeconds / ROTATION_ANIMATION_SECONDS);
        float eased = t * t * (3 - 2 * t);
        return yawAnimationFrom + (yawAnimationTo - yawAnimationFrom) * eased;
    }

    /** True while a Q/E rotation is animating. */
    public boolean isRotating() {
        return yawAnimating;
    }

    /**
     * Snaps the focus to the player's floor position: the
     * director calls this when entering the mode, so the view
     * starts on the player instead of on a stale focus. The
     * look-ahead resets too — there is no movement direction
     * to lead with yet.
     */
    public void snapToPlayer() {
        focus = playerFloor();
        lastPlayerFloor = focus;
        lookAheadDirection = Vec3.ZERO;
        followEngaged = false;
    }

    /** The viewport size the cursor NDC is computed from (the director reports the framebuffer size). */
    public void setViewportSize(float width, float height) {
        if (width > 0 && height > 0) {
            viewportWidth = width;
            viewportHeight = height;
        }
    }

    /** The forward direction from the current yaw and pitch. */
    public Vec3 forward() {
        float yaw = yawRadians();
        float pitch = pitchRadians();
        float cosPitch = (float) Math.cos(pitch);
        return new Vec3(
                (float) (-Math.sin(yaw) * cosPitch),
                (float) -Math.sin(pitch),
                (float) (-Math.cos(yaw) * cosPitch)).normalised();
    }

    /** The right direction from the current yaw (level, on the floor). */
    public Vec3 right() {
        return forward().cross(up(yawRadians())).normalised();
    }

    /**
     * The ground point under a cursor NDC point, at the current
     * zoom: the wheel zooms about this point, so the ground
     * under the cursor stays under the cursor. The screen-up
     * direction on the ground is the camera up projected onto
     * the floor and stretched by the ray's slant (1/tan of the
     * pitch for isometric; the camera up itself, which is
     * horizontal, for top-down).
     */
    public Vec3 groundPointUnderCursor(Vec2 cursorNdc, float aspect) {
        Vec3 screenUpGround = screenUpGroundVector();
        return focus
                .add(right().multiply(cursorNdc.x() * orthoHalfHeight * aspect))
                .add(screenUpGround.multiply(cursorNdc.y() * orthoHalfHeight));
    }

    /**
     * Zooms about the cursor's ground point: the ortho size
     * changes by the wheel, and the focus shifts so the same
     * ground point stays under the cursor. A zoom with the
     * cursor on the screen centre leaves the focus alone.
     */
    public void zoom(float scrollDelta, Vec2 cursorNdc, float aspect) {
        float newSize = Math.min(MAX_ORTHO_HALF_HEIGHT, Math.max(MIN_ORTHO_HALF_HEIGHT,
                orthoHalfHeight * (float) Math.pow(ZOOM_PER_NOTCH, scrollDelta)));
        if (Float.compare(newSize, orthoHalfHeight) == 0) {
            return;
        }
        Vec3 ground = groundPointUnderCursor(cursorNdc, aspect);
        orthoHalfHeight = newSize;
        Vec3 screenUpGround = screenUpGroundVector();
        focus = ground
                .subtract(right().multiply(cursorNdc.x() * newSize * aspect))
                .subtract(screenUpGround.multiply(cursorNdc.y() * newSize));
        focus = new Vec3(focus.x(), 0, focus.z());
    }

    @Override
    public void updateLook(InputManager input, float dtSeconds) {
        // Q/E rotate in 90° steps: Q orbits the view left
        // (counter-clockwise from above), E right. A step taken
        // mid-animation restarts from the current (animated)
        // yaw, so a double-tap never snaps the view.
        if (input.rawKeysPressed().contains(GLFW_KEY_Q)) {
            rotateSteps(1);
        }
        if (input.rawKeysPressed().contains(GLFW_KEY_E)) {
            rotateSteps(-1);
        }
        advanceRotation(dtSeconds);
    }

    @Override
    public void updateMovement(InputManager input, float dtSeconds, Scene scene) {
        // WASD / arrows pan the focus, screen-relative: W pans
        // up-screen (away from the camera along the floor), D
        // pans right. A diagonal pan is no faster than a
        // straight one.
        Vec2 move = input.moveVector();
        if (move.x() != 0 || move.y() != 0) {
            Vec3 pan = right().multiply(move.x()).add(screenUpGround().multiply(move.y()));
            focus = focus.add(pan.normalised().multiply(PAN_METRES_PER_SECOND * dtSeconds));
            focus = new Vec3(focus.x(), 0, focus.z());
        }
        // The wheel zooms about the cursor's ground point.
        if (input.scrollDelta() != 0) {
            zoom(input.scrollDelta(), cursorNdc(input), aspect());
        }
        followPlayer(dtSeconds);
    }

    @Override
    public CameraPose pose() {
        Vec3 forward = forward();
        Vec3 position = focus.subtract(forward.multiply(CAMERA_DISTANCE_METRES));
        return new CameraPose(position, forward, up(yawRadians()));
    }

    private void rotateSteps(int direction) {
        yawAnimationFrom = yawRadians();
        yawAnimationTo = yawAnimationFrom + direction * (float) Math.PI / 2;
        yawSteps = Math.floorMod(yawSteps + direction, 4);
        yawAnimationElapsedSeconds = 0;
        yawAnimating = true;
    }

    private void advanceRotation(float dtSeconds) {
        if (!yawAnimating) {
            return;
        }
        yawAnimationElapsedSeconds += dtSeconds;
        if (yawAnimationElapsedSeconds >= ROTATION_ANIMATION_SECONDS) {
            yawAnimating = false;
        }
    }

    /**
     * The focus follows the player: only while the player
     * moves, and only once the player has stepped beyond the
     * 1 m dead zone from the focus — inside it the camera does
     * not jitter on small movements, and while the player
     * stands still a WASD pan stays put instead of being
     * pulled back. The follow target is the player plus a 1 m
     * look-ahead in the movement direction, so the player is
     * not always dead-centre; the focus closes on it
     * exponentially. A pan the player does not follow stays
     * put until the player walks far enough to re-engage the
     * follow.
     */
    private void followPlayer(float dtSeconds) {
        Vec3 playerFloor = playerFloor();
        if (lastPlayerFloor == null) {
            lastPlayerFloor = playerFloor;
            return;
        }
        Vec3 delta = playerFloor.subtract(lastPlayerFloor);
        float moved = (float) Math.sqrt(delta.x() * delta.x() + delta.z() * delta.z());
        lastPlayerFloor = playerFloor;
        if (moved <= 1e-6f) {
            followEngaged = false;
            return;
        }
        lookAheadDirection = delta.multiply(1 / moved);
        if (!followEngaged) {
            Vec3 toPlayer = playerFloor.subtract(focus);
            float distance = (float) Math.sqrt(toPlayer.x() * toPlayer.x() + toPlayer.z() * toPlayer.z());
            if (distance <= FOLLOW_DEAD_ZONE_METRES) {
                return;
            }
            followEngaged = true;
        }
        Vec3 desired = playerFloor.add(lookAheadDirection.multiply(FOLLOW_LOOK_AHEAD_METRES));
        float t = 1 - (float) Math.exp(-FOLLOW_RATE_PER_SECOND * dtSeconds);
        focus = focus.add(desired.subtract(focus).multiply(t));
        focus = new Vec3(focus.x(), 0, focus.z());
    }

    /** The screen-up direction on the ground, normalised (W pans along this). */
    Vec3 screenUpGround() {
        return screenUpGroundVector().normalised();
    }

    /**
     * The screen-up direction on the ground, unnormalised: its
     * length is the slant of the view ray (1/tan of the pitch
     * for isometric, 1 for top-down), which is what the
     * cursor-ground-point maths needs.
     */
    private Vec3 screenUpGroundVector() {
        Vec3 forward = forward();
        Vec3 up = up(yawRadians());
        Vec3 upGround = new Vec3(up.x(), 0, up.z());
        Vec3 forwardGround = new Vec3(forward.x(), 0, forward.z());
        if (Math.abs(forward.y()) < 1e-6f) {
            return upGround;
        }
        return upGround.subtract(forwardGround.multiply(up.y() / forward.y()));
    }

    /** The player's position on the floor (the eye height is not part of the focus). */
    private Vec3 playerFloor() {
        Vec3 eye = player.position();
        return new Vec3(eye.x(), 0, eye.z());
    }

    /** The cursor in NDC (-1..1), from the input's cursor position and the viewport size. */
    private Vec2 cursorNdc(InputManager input) {
        Vec2 cursor = input.cursorPosition();
        return new Vec2(2 * cursor.x() / viewportWidth - 1, 1 - 2 * cursor.y() / viewportHeight);
    }

    private float aspect() {
        return viewportWidth / Math.max(1, viewportHeight);
    }
}

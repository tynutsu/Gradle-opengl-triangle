package input;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import scene.Camera;
import scene.CameraSystem;
import scene.Entity;
import scene.Mat4;
import scene.Parent;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

/**
 * The first-person player controller (Chapter 06 §6.1):
 * at the end of Phase 5 the player can walk, look, jump,
 * interact and pause — walking arrives with input, which is
 * what the editor's Play mode was waiting on.
 *
 * <p>This is the Phase 5 controller, not Chapter 09's:
 * it walks on a flat floor (y = 0, eye at 1.6 m) with no
 * collision, no stairs and no slopes. The capsule +
 * kinematic controller with ground detection, step-up and
 * slope limits is Chapter 09 (Issue 18) — this class moves
 * the camera, and Chapter 09 replaces the movement, not
 * the input. The parameters match Chapter 09's
 * {@code CharacterController} defaults (walk 4 m/s, sprint
 * 7 m/s, jump 5 m/s, coyote 0.1 s) so the feel carries over.
 *
 * <p>The controller drives one entity's transform — the
 * scene's main camera, else the first camera, else the
 * {@code PlayerStart} marker — so the renderer and the
 * audio listener (which both read the scene) follow the
 * player with no special case. The drive entity must be a
 * root entity: a parented camera's local transform is not
 * the world pose, and the controller logs a WARN and does
 * nothing in that case rather than moving the wrong thing.
 * Play mode's snapshot restores the scene on Stop, so the
 * drive entity's transform is exactly as before Play.
 */
public final class PlayerController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlayerController.class);

    /** Eye height above the feet, in metres (Chapter 03 §3.2.1). */
    public static final float EYE_HEIGHT = 1.6f;
    /** Walking speed in m/s (Chapter 09's CharacterController default). */
    public static final float WALK_SPEED = 4.0f;
    /** Sprinting speed in m/s (Chapter 09's CharacterController default). */
    public static final float SPRINT_SPEED = 7.0f;
    /** The upward velocity set on jump, in m/s. */
    public static final float JUMP_VELOCITY = 5.0f;
    /** Gravity, in m/s². */
    public static final float GRAVITY = 12.0f;
    /** Coyote time: the player can jump for this long after leaving the ground (a named, tested value). */
    public static final float COYOTE_TIME_SECONDS = 0.1f;
    /** How far the player looks up or down, in degrees. */
    public static final float MAX_PITCH_DEGREES = 89.0f;
    /** Distance walked between footstep events, in metres. */
    public static final float STEP_DISTANCE = 1.6f;
    /** Head-bob amplitude in metres (Chapter 15 §15.3): a tiny, optional bob, off by default. */
    public static final float HEAD_BOB_AMPLITUDE = 0.02f;

    /** Fired once per footstep, at the player's position. */
    public interface StepListener {
        void onStep(Vec3 position);
    }

    private Vec3 position = new Vec3(0, EYE_HEIGHT, 0);
    private float yawRadians;
    private float pitchRadians;
    private float verticalVelocity;
    private boolean grounded = true;
    private float coyoteRemainingSeconds;
    private float distanceSinceStep;
    private Entity driveEntity;
    private Camera driveCamera = Camera.DEFAULT;
    private StepListener stepListener;
    private boolean headBobEnabled;
    private float totalDistanceWalked;
    private float bobAmount;

    /** The eye position. */
    public Vec3 position() {
        return position;
    }

    /**
     * The eye position with head bob applied (Chapter 15 §15.3):
     * the bob rides on the eye, never on the feet — the physics
     * position ({@link #position()}) stays the ground truth, so
     * the bob can never move the player or accumulate error.
     * With bob off (the default) this is exactly
     * {@link #position()}.
     */
    public Vec3 eyePosition() {
        if (!headBobEnabled || bobAmount <= 0) {
            return position;
        }
        float phase = (float) (Math.PI * 2 * totalDistanceWalked / STEP_DISTANCE);
        return position.add(new Vec3(0, HEAD_BOB_AMPLITUDE * (float) Math.sin(phase) * bobAmount, 0));
    }

    /** Enables or disables head bob. Off by default: bob is a motion-sickness trigger (Chapter 15 §15.3). */
    public void setHeadBobEnabled(boolean enabled) {
        headBobEnabled = enabled;
    }

    /** True when head bob is enabled. */
    public boolean headBobEnabled() {
        return headBobEnabled;
    }

    /** The yaw in radians (0 faces −Z; turning right decreases it). */
    public float yawRadians() {
        return yawRadians;
    }

    /** The pitch in radians (positive looks up), clamped to ±89°. */
    public float pitchRadians() {
        return pitchRadians;
    }

    /** True while the player's feet are on the floor. */
    public boolean isGrounded() {
        return grounded;
    }

    /** The entity this controller drives, or null when none is attached. */
    public Entity driveEntity() {
        return driveEntity;
    }

    /** The step listener (footsteps), or null. */
    public void setStepListener(StepListener listener) {
        stepListener = listener;
    }

    /** The forward direction from the current yaw and pitch. */
    public Vec3 forward() {
        float cosPitch = (float) Math.cos(pitchRadians);
        return new Vec3(
                (float) (-Math.sin(yawRadians) * cosPitch),
                (float) Math.sin(pitchRadians),
                (float) (-Math.cos(yawRadians) * cosPitch)).normalised();
    }

    /** The right direction from the current yaw (level, no pitch). */
    public Vec3 right() {
        return new Vec3((float) Math.cos(yawRadians), 0, (float) -Math.sin(yawRadians));
    }

    /**
     * Attaches to a scene: the drive entity is the main
     * camera, else the first camera, else the
     * {@code PlayerStart} marker. Returns false (and logs a
     * WARN) when the drive entity is parented or the scene
     * has no camera and no marker — the controller then does
     * nothing rather than moving the wrong thing.
     */
    public boolean attach(Scene scene) {
        driveEntity = null;
        driveCamera = Camera.DEFAULT;
        Entity cameraEntity = null;
        for (Entity entity : scene.entitiesWith(Camera.class)) {
            Camera camera = scene.getComponent(entity, Camera.class);
            if (camera != null && camera.isMain()) {
                cameraEntity = entity;
                driveCamera = camera;
                break;
            }
            if (cameraEntity == null) {
                cameraEntity = entity;
                driveCamera = camera;
            }
        }
        if (cameraEntity == null) {
            for (Entity entity : scene.entities()) {
                if ("PlayerStart".equals(scene.nameOf(entity))) {
                    cameraEntity = entity;
                    break;
                }
            }
        }
        if (cameraEntity == null) {
            LOGGER.warn("PlayerController has no camera and no PlayerStart to drive; walking is disabled");
            return false;
        }
        if (scene.getComponent(cameraEntity, Parent.class) != null) {
            LOGGER.warn("PlayerController cannot drive '{}': it is parented, and the controller needs "
                    + "a root entity; walking is disabled", scene.nameOf(cameraEntity));
            return false;
        }
        driveEntity = cameraEntity;
        spawnFromScene(scene);
        return true;
    }

    /** Spawns at the drive entity's pose. The drive entity is a root (see {@link #attach}), so its local transform is its world pose — no transform-system run is needed first. */
    public void spawnFromScene(Scene scene) {
        if (driveEntity == null) {
            return;
        }
        Transform transform = scene.getComponent(driveEntity, Transform.class);
        if (transform == null) {
            return;
        }
        Vec3 eye = transform.position();
        Vec3 forward = Mat4.rotationYXZ(transform.rotationEulerDegrees())
                .transformDirection(new Vec3(0, 0, -1)).normalised();
        spawn(eye, forward);
    }

    /** Spawns at an eye position facing a direction. A spawn above eye height starts airborne (gravity brings the player to the floor); a spawn at or below eye height starts grounded on the floor. */
    public void spawn(Vec3 eyePosition, Vec3 forward) {
        position = new Vec3(eyePosition.x(), Math.max(EYE_HEIGHT, eyePosition.y()), eyePosition.z());
        yawRadians = (float) Math.atan2(-forward.x(), -forward.z());
        pitchRadians = (float) Math.asin(Math.max(-1, Math.min(1, forward.y())));
        verticalVelocity = 0;
        grounded = eyePosition.y() <= EYE_HEIGHT;
        coyoteRemainingSeconds = 0;
        distanceSinceStep = 0;
        totalDistanceWalked = 0;
        bobAmount = 0;
    }

    /**
     * One frame of walking: look from the input's look
     * delta, move from its move vector, jump on the jump
     * edge, gravity and the floor while airborne. The drive
     * entity's transform is written when a scene is
     * attached; without one the pose is still tracked (the
     * unit tests drive it that way).
     *
     * <p>The frame is split so the camera director can honour
     * the transition rule (Chapter 15 §15.4a): look stays
     * live while blending, movement does not. {@link #updateLook}
     * applies the look delta; {@link #updateMovement} applies
     * the rest and writes the drive entity.
     */
    public void update(InputManager input, float deltaSeconds, Scene scene) {
        updateLook(input.lookDelta());
        updateMovement(input, deltaSeconds, scene);
    }

    /**
     * Applies one frame of look input: yaw from the look
     * delta's x, pitch from its y, clamped to ±89° (Chapter 15
     * §15.3 — looking straight up/down flips the view, so the
     * clamp is a named rule, not a tuning accident).
     */
    public void updateLook(Vec2 lookDelta) {
        yawRadians -= lookDelta.x();
        pitchRadians -= lookDelta.y();
        float maxPitch = (float) Math.toRadians(MAX_PITCH_DEGREES);
        pitchRadians = Math.max(-maxPitch, Math.min(maxPitch, pitchRadians));
    }

    /**
     * Applies one frame of movement input: walk/sprint from the
     * move vector, jump on the jump edge, gravity and the floor
     * while airborne, footsteps, and head-bob tracking. The
     * drive entity's transform is written when a scene is
     * attached; without one the pose is still tracked.
     */
    public void updateMovement(InputManager input, float deltaSeconds, Scene scene) {
        Vec2 move = input.moveVector();
        float speed = input.isDown(InputAction.SPRINT) ? SPRINT_SPEED : WALK_SPEED;
        Vec3 forward = new Vec3((float) -Math.sin(yawRadians), 0, (float) -Math.cos(yawRadians));
        Vec3 right = right();
        Vec3 horizontal = forward.multiply(move.y()).add(right.multiply(move.x()));
        float horizontalLength = (float) Math.sqrt(horizontal.x() * horizontal.x()
                + horizontal.z() * horizontal.z());
        if (horizontalLength > 0) {
            horizontal = horizontal.multiply(1 / horizontalLength);
        }
        Vec3 displacement = horizontal.multiply(speed * deltaSeconds);
        position = position.add(displacement);

        if (input.wasPressed(InputAction.JUMP) && (grounded || coyoteRemainingSeconds > 0)) {
            verticalVelocity = JUMP_VELOCITY;
            grounded = false;
            coyoteRemainingSeconds = 0;
        }
        if (!grounded) {
            verticalVelocity -= GRAVITY * deltaSeconds;
            position = new Vec3(position.x(), position.y() + verticalVelocity * deltaSeconds, position.z());
            coyoteRemainingSeconds = Math.max(0, coyoteRemainingSeconds - deltaSeconds);
            if (position.y() <= EYE_HEIGHT) {
                position = new Vec3(position.x(), EYE_HEIGHT, position.z());
                verticalVelocity = 0;
                grounded = true;
            }
        } else {
            coyoteRemainingSeconds = COYOTE_TIME_SECONDS;
        }

        float walked = (float) Math.sqrt(displacement.x() * displacement.x()
                + displacement.z() * displacement.z());
        if (grounded && walked > 0) {
            distanceSinceStep += walked;
            totalDistanceWalked += walked;
            // The bob eases in over ~1/6 s of walking and out
            // just as fast when the player stops, so stopping
            // mid-stride settles the eye back to eye height
            // instead of freezing it off-centre.
            bobAmount = Math.min(1, bobAmount + 6 * deltaSeconds);
            while (distanceSinceStep >= STEP_DISTANCE) {
                distanceSinceStep -= STEP_DISTANCE;
                if (stepListener != null) {
                    stepListener.onStep(position);
                }
            }
        } else {
            bobAmount = Math.max(0, bobAmount - 6 * deltaSeconds);
        }
        if (scene != null && driveEntity != null) {
            applyToScene(scene);
        }
    }

    /** Writes the pose into the drive entity's transform (pitch, yaw, 0 — the YXZ convention). */
    private void applyToScene(Scene scene) {
        Transform transform = scene.getComponent(driveEntity, Transform.class);
        if (transform == null) {
            return;
        }
        transform.setPosition(position);
        transform.setRotationEulerDegrees(new Vec3(
                (float) Math.toDegrees(pitchRadians),
                (float) Math.toDegrees(yawRadians), 0));
        transform.markDirty();
    }

    /** The game camera for this frame: the controller's pose through the drive camera's projection. */
    public CameraSystem.ResolvedCamera camera(float aspect) {
        Vec3 eye = eyePosition();
        Vec3 target = eye.add(forward());
        Mat4 view = Mat4.lookAt(eye, target, new Vec3(0, 1, 0));
        return new CameraSystem.ResolvedCamera(driveCamera, view,
                driveCamera.projectionMatrix(aspect));
    }
}

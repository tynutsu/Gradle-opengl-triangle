package input;

import scene.CameraPose;
import scene.Ray;
import scene.Scene;
import scene.Vec3;

/**
 * The first-person controller (Chapter 15 §15.3): the camera is
 * the player's eye. It is a thin wrapper over
 * {@link PlayerController} — the walking, looking, jumping and
 * footsteps already live there (Chapter 06 §6.1) and are not
 * re-implemented here. This controller adds only the camera
 * view of that state: the eye position (with head bob, when
 * enabled) and the interaction ray from the screen centre.
 *
 * <p>First-person has no camera smoothing: the camera follows
 * the character controller exactly (Chapter 15 §15.3 — smoothing
 * a first-person camera causes motion sickness). The only
 * smoothing is on the player's velocity, in the controller.
 */
public final class FirstPersonCameraController implements CameraController {

    private static final Vec3 UP = new Vec3(0, 1, 0);

    private final PlayerController player;

    public FirstPersonCameraController(PlayerController player) {
        this.player = player;
    }

    @Override
    public void updateLook(InputManager input, float dtSeconds) {
        player.updateLook(input.lookDelta());
    }

    @Override
    public void updateMovement(InputManager input, float dtSeconds, Scene scene) {
        player.updateMovement(input, dtSeconds, scene);
    }

    @Override
    public CameraPose pose() {
        return new CameraPose(player.eyePosition(), player.forward(), UP);
    }

    /**
     * The interaction raycast (Chapter 15 §15.3): from the eye,
     * through the screen centre — the centre dot in the HUD is
     * the first-person interaction point. The ray is the API the
     * interaction system (Chapter 09) consumes; the hit test
     * against the physics world arrives with it.
     */
    public Ray interactionRay() {
        return new Ray(player.eyePosition(), player.forward());
    }
}

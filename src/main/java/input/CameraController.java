package input;

import scene.CameraPose;
import scene.Scene;

/**
 * One camera mode's controller (Chapter 15 §15.2): the director
 * owns the active controller and the transitions between them.
 *
 * <p>The frame is split in two on purpose. Look stays live
 * while the director is blending between modes; movement does
 * not (Chapter 15 §15.4a — the player cannot move mid-blend).
 * The director calls {@link #updateLook} every frame and
 * {@link #updateMovement} only outside a blend, so a controller
 * never has to know whether a blend is running.
 */
public interface CameraController {

    /** Applies one frame of look input (mouse / right stick). Always live, even mid-blend. */
    void updateLook(InputManager input, float dtSeconds);

    /** Applies one frame of movement input. Skipped while the director is blending. */
    void updateMovement(InputManager input, float dtSeconds, Scene scene);

    /** The camera pose this controller wants right now: a pure query, no input. */
    CameraPose pose();
}

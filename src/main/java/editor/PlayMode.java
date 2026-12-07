package editor;

import scene.Camera;
import scene.CameraSystem;
import scene.Entity;
import scene.Mat4;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;
import scene.Transform;
import scene.Vec3;

/**
 * Play mode (Chapter 04 §4.7): play-in-editor, Phase 3 scope.
 *
 * <p>Play takes an in-memory snapshot of the scene (its canonical
 * JSON text, never a file write), switches the viewport to the game
 * camera, and runs the game loop in the viewport — the same
 * scheduler the shipped game runs, so what plays here is what
 * ships. Pause freezes {@code dt} at zero but keeps rendering, so
 * a frozen frame can be inspected. Stop restores the snapshot
 * exactly: the scene file is byte-identical to before Play.</p>
 *
 * <p>Phase 3 honesty, recorded here and in ADR 0010: Play is a
 * <em>preview</em>, not a playable game. The game camera is fixed
 * — walking arrives with input in Chapter 06 (Issue 15) — and
 * there is no physics, audio or scripting system on main yet to
 * enable, so Play runs the systems that exist (the transform
 * system, through the PBR renderer) and nothing else. Scripts'
 * runtime state, audio state, physics RNG and particle state are
 * not in the JSON and are not restored byte-identically; the
 * 'byte-identical' claim is scoped to the scene file, exactly as
 * the plan scopes it.</p>
 *
 * <p>Phase 5 (Issue 15, ADR 0012): walking has arrived — the
 * editor drives the game camera from the player controller
 * (see {@link #gameCamera(Scene, float, input.PlayerController)}),
 * and the shipped game does the same in {@code Main}. The
 * fixed-camera fallback above still applies to a scene the
 * controller cannot attach to (no camera, no PlayerStart).
 * There is still no physics, scripting or gameplay system on
 * main, so Play walks on a flat floor at eye height and
 * nothing moves, sounds or runs beyond that.</p>
 *
 * <p>The snapshot is plain text and the restore parses it back
 * through {@link SceneSerializer#fromJson}, so a restore can only
 * produce a scene the loader accepts — a corrupt snapshot is a
 * loud failure, never a half-restored scene.</p>
 */
public final class PlayMode {

    /** Whether the editor is editing, playing, or paused. */
    public enum State {
        EDITING, PLAYING, PAUSED
    }

    private State state = State.EDITING;
    /** The snapshot JSON, taken at Play; null unless playing or paused. */
    private String snapshotJson;

    /** The current state. */
    public State state() {
        return state;
    }

    /** True when the editor is editing (not playing or paused). */
    public boolean isEditing() {
        return state == State.EDITING;
    }

    /** True while the game is running in the viewport. */
    public boolean isPlaying() {
        return state == State.PLAYING;
    }

    /** True while the game is frozen mid-play. */
    public boolean isPaused() {
        return state == State.PAUSED;
    }

    /**
     * Starts Play: snapshots the scene in memory and switches to
     * PLAYING. A second Play — or Play while paused — is a no-op
     * that returns false, never a crash and never a second
     * snapshot: the snapshot is the scene as it was before the
     * first Play, and overwriting it mid-play would lose the
     * restore point.
     */
    public boolean start(Scene scene) {
        if (state != State.EDITING) {
            return false;
        }
        snapshotJson = new SceneSerializer().toJson(scene);
        state = State.PLAYING;
        return true;
    }

    /**
     * Pauses: only from PLAYING. Returns false from any other
     * state, so pausing while editing or already paused is a
     * no-op, never a crash.
     */
    public boolean pause() {
        if (state != State.PLAYING) {
            return false;
        }
        state = State.PAUSED;
        return true;
    }

    /**
     * Resumes: only from PAUSED. Returns false from any other
     * state.
     */
    public boolean resume() {
        if (state != State.PAUSED) {
            return false;
        }
        state = State.PLAYING;
        return true;
    }

    /**
     * Stops Play and returns the scene as it was before Play,
     * parsed back from the snapshot. The returned scene is a new
     * object: the caller restores it into the live scene (see
     * {@link Scene#copyFrom}) so selection and undo keep working
     * against the same scene object. Returns null when not
     * playing or paused — stopping while editing is a no-op.
     * After a stop the snapshot is gone: a second Stop restores
     * nothing.
     */
    public Scene stop() {
        if (state == State.EDITING || snapshotJson == null) {
            return null;
        }
        String json = snapshotJson;
        snapshotJson = null;
        state = State.EDITING;
        try {
            return new SceneSerializer().fromJson(json);
        } catch (SceneLoadException e) {
            // The snapshot came from this same serializer moments
            // ago, so a parse failure here means the snapshot was
            // corrupted in memory — loud, never silent.
            throw new IllegalStateException("Play snapshot could not be restored: " + e.getMessage(), e);
        }
    }

    /**
     * The delta time the game loop runs with: zero while paused
     * (the frame still renders, so a frozen frame can be
     * inspected), the real delta otherwise. Editing passes its
     * delta through unchanged.
     */
    public float effectiveDt(float dtSeconds) {
        return state == State.PAUSED ? 0f : dtSeconds;
    }

    /**
     * The game camera for one frame, driven by the player
     * controller (Chapter 06, Issue 15): the controller's
     * pose is the camera. A controller that never attached
     * (no camera entity, no PlayerStart marker in the
     * scene) has no drive entity, and the fixed game camera
     * below is used instead.
     */
    public static CameraSystem.ResolvedCamera gameCamera(Scene scene, float aspect,
                                                         input.PlayerController controller) {
        if (controller != null && controller.driveEntity() != null) {
            return controller.camera(aspect);
        }
        return gameCamera(scene, aspect);
    }

    /**
     * The game camera for one frame: the scene's main camera (or
     * first camera, or the documented default) through
     * {@link CameraSystem#resolve} — except that a scene with no
     * camera at all renders from its {@code PlayerStart} marker
     * when it has one, so the worked example (Chapter 04 §4.8)
     * previews the room from the spawn point instead of from the
     * default (0, 1.6, 5). The marker is a named Empty: its
     * world position is the camera position and its world −Z is
     * the view direction, the same rule the camera system uses
     * for a camera entity. With a camera in the scene the marker
     * is ignored — an authored camera always wins.
     */
    public static CameraSystem.ResolvedCamera gameCamera(Scene scene, float aspect) {
        if (!scene.entitiesWith(Camera.class).isEmpty()) {
            return CameraSystem.resolve(scene, aspect);
        }
        Entity playerStart = playerStart(scene);
        if (playerStart == null) {
            return CameraSystem.resolve(scene, aspect);
        }
        Transform transform = scene.getComponent(playerStart, Transform.class);
        if (transform == null) {
            return CameraSystem.resolve(scene, aspect);
        }
        Vec3 position = transform.worldMatrix().transformPoint(Vec3.ZERO);
        Vec3 forward = transform.worldMatrix().transformDirection(new Vec3(0, 0, -1)).normalised();
        Vec3 up = transform.worldMatrix().transformDirection(new Vec3(0, 1, 0)).normalised();
        Mat4 view = Mat4.lookAt(position, position.add(forward), up);
        return new CameraSystem.ResolvedCamera(Camera.DEFAULT, view,
                Camera.DEFAULT.projectionMatrix(aspect));
    }

    /** The entity named {@code PlayerStart}, or null when the scene has none. */
    private static Entity playerStart(Scene scene) {
        for (Entity entity : scene.entities()) {
            if ("PlayerStart".equals(scene.nameOf(entity))) {
                return entity;
            }
        }
        return null;
    }
}

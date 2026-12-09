package scene;

/**
 * The camera modes a camera entity can be in (Chapter 15 §15.2).
 * The mode is a property of the camera component, so a level can
 * start in one mode and switch to another at runtime — the
 * {@code CameraDirector} (input package) chooses between the
 * scene's cameras by mode.
 *
 * <p>Issue 18 owns the first three modes. Isometric and
 * top-down arrive with Issue 19 (GitHub #24); a scene file
 * naming a mode this build does not know is a load error,
 * not a silent fallback (SceneSerializer).</p>
 */
public enum CameraMode {

    /** First-person: the camera is the player's eye (Chapter 15 §15.3). */
    FIRST_PERSON("first_person"),
    /** Third-person: behind and above the player, shoulder offset (Chapter 15 §15.5). */
    THIRD_PERSON("third_person"),
    /** Free: the editor / spectator fly camera (Chapter 15 §15.5). */
    FREE("free"),
    /** Isometric: orthographic, yaw 45°, pitch 35.264° (Chapter 15 §15.4). */
    ISOMETRIC("isometric"),
    /** Top-down: orthographic, pitch 90° (Chapter 15 §15.5). */
    TOP_DOWN("top_down");

    private final String id;

    CameraMode(String id) {
        this.id = id;
    }

    /** The id used in scene files, e.g. {@code "first_person"}. */
    public String id() {
        return id;
    }

    /** Parses a scene-file id; unknown ids are rejected, never guessed. */
    public static CameraMode fromId(String id) {
        for (CameraMode mode : values()) {
            if (mode.id.equals(id)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Unknown camera mode: " + id);
    }
}

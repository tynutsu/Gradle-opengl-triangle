package input;

/**
 * One input profile (Chapter 06 §6.6): a named set of
 * bindings plus the settings that go with them. Two ship
 * with the game:
 *
 * <ul>
 *   <li>{@code Default} — the standard map and settings.</li>
 *   <li>{@code Accessible} — larger dead zones, sprint as a
 *       toggle, interact on a single large button, reduced
 *       look sensitivity.</li>
 * </ul>
 *
 * <p>Profiles are files in {@code config/input-profiles/*.json},
 * so they can be shared and backed up. The user can create,
 * rename, duplicate and delete custom profiles; switching
 * profiles applies immediately. 'Left-handed' is a saved
 * remap, not a first-class profile (mouse-handedness is
 * hardware): it ships as a bindings-only file, loaded over
 * the Default settings.
 */
public final class InputProfile {

    /** The Default profile's name. */
    public static final String DEFAULT_NAME = "Default";
    /** The Accessible profile's name. */
    public static final String ACCESSIBLE_NAME = "Accessible";

    private final String name;
    private final ActionMap actionMap;
    private final InputSettings settings;

    /** A profile with a name, an action map and settings. */
    public InputProfile(String name, ActionMap actionMap, InputSettings settings) {
        if (name == null || name.isBlank() || actionMap == null || settings == null) {
            throw new IllegalArgumentException("A profile needs a name, an action map and settings");
        }
        this.name = name;
        this.actionMap = actionMap;
        this.settings = settings;
    }

    /** The profile's name. */
    public String name() {
        return name;
    }

    /** The profile's action map. */
    public ActionMap actionMap() {
        return actionMap;
    }

    /** The profile's settings. */
    public InputSettings settings() {
        return settings;
    }

    /** The Accessible profile's settings over the defaults (dead zone 0.25, sprint toggle, sensitivity 0.6). */
    public static InputSettings accessibleSettings() {
        InputSettings settings = new InputSettings();
        settings.setDeadZone(0.25f);
        settings.setMouseSensitivity(0.6f);
        settings.setSprintToggle(true);
        return settings;
    }
}

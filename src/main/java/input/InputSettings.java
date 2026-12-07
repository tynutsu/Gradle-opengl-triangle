package input;

/**
 * The input settings (Chapter 06 §6.5, Chapter 07 §7.6): the
 * {@code "input"} block of {@code config/user-settings.json}.
 * Values are clamped on load with a WARN naming the key, the
 * value and the clamp (Chapter 07's rule); the settings UI
 * always shows the effective values, so the UI and the file
 * can never disagree silently.
 */
public final class InputSettings {

    /** Default mouse sensitivity (range 0.1–5.0). */
    public static final float DEFAULT_SENSITIVITY = 1.0f;
    /** Minimum mouse sensitivity. */
    public static final float MIN_SENSITIVITY = 0.1f;
    /** Maximum mouse sensitivity. */
    public static final float MAX_SENSITIVITY = 5.0f;
    /** Default stick dead zone (range 0.00–0.50, steps of 0.01). */
    public static final float DEFAULT_DEAD_ZONE = 0.15f;
    /** Maximum stick dead zone. */
    public static final float MAX_DEAD_ZONE = 0.50f;
    /** Default trigger dead zone (triggers rest at 0, not at centre). */
    public static final float DEFAULT_TRIGGER_DEAD_ZONE = 0.05f;
    /** Default response curve. */
    public static final ResponseCurve DEFAULT_RESPONSE_CURVE = ResponseCurve.LINEAR;
    /** Default active profile. */
    public static final String DEFAULT_PROFILE = "Default";

    private float mouseSensitivity = DEFAULT_SENSITIVITY;
    private boolean invertY;
    private float deadZone = DEFAULT_DEAD_ZONE;
    private float triggerDeadZone = DEFAULT_TRIGGER_DEAD_ZONE;
    private ResponseCurve responseCurve = DEFAULT_RESPONSE_CURVE;
    private String activeProfile = DEFAULT_PROFILE;
    /**
     * Whether sprint is a toggle (press once to sprint, press
     * again to stop) rather than hold-to-sprint. The
     * Accessible profile turns this on.
     */
    private boolean sprintToggle;

    /** Mouse sensitivity, 0.1–5.0 (default 1.0). */
    public float mouseSensitivity() {
        return mouseSensitivity;
    }

    /** Sets the mouse sensitivity, clamped to 0.1–5.0. */
    public void setMouseSensitivity(float sensitivity) {
        mouseSensitivity = clamp(sensitivity, MIN_SENSITIVITY, MAX_SENSITIVITY);
    }

    /** Whether mouse Y is inverted (looking up moves the view down). */
    public boolean invertY() {
        return invertY;
    }

    /** Sets the invert-Y toggle. */
    public void setInvertY(boolean invertY) {
        this.invertY = invertY;
    }

    /** The stick dead zone, 0.00–0.50 (default 0.15). */
    public float deadZone() {
        return deadZone;
    }

    /** Sets the stick dead zone, clamped to 0.00–0.50. */
    public void setDeadZone(float deadZone) {
        this.deadZone = clamp(deadZone, 0, MAX_DEAD_ZONE);
    }

    /** The trigger dead zone, 0.00–0.50 (default 0.05). */
    public float triggerDeadZone() {
        return triggerDeadZone;
    }

    /** Sets the trigger dead zone, clamped to 0.00–0.50. */
    public void setTriggerDeadZone(float triggerDeadZone) {
        this.triggerDeadZone = clamp(triggerDeadZone, 0, MAX_DEAD_ZONE);
    }

    /** The response curve applied after the dead zone. */
    public ResponseCurve responseCurve() {
        return responseCurve;
    }

    /** Sets the response curve (null means the default). */
    public void setResponseCurve(ResponseCurve responseCurve) {
        this.responseCurve = responseCurve == null ? DEFAULT_RESPONSE_CURVE : responseCurve;
    }

    /** The active profile's name (stored in user settings). */
    public String activeProfile() {
        return activeProfile;
    }

    /** Sets the active profile's name (blank means the default). */
    public void setActiveProfile(String activeProfile) {
        this.activeProfile = activeProfile == null || activeProfile.isBlank()
                ? DEFAULT_PROFILE : activeProfile;
    }

    /** Whether sprint is a toggle (Accessible profile) rather than hold-to-sprint. */
    public boolean sprintToggle() {
        return sprintToggle;
    }

    /** Sets whether sprint is a toggle. */
    public void setSprintToggle(boolean sprintToggle) {
        this.sprintToggle = sprintToggle;
    }

    /**
     * Copies another settings' values into these — except
     * the active profile name, which is the user's setting,
     * not the profile's. Used when a profile is applied.
     */
    public void copyFrom(InputSettings other) {
        mouseSensitivity = other.mouseSensitivity;
        invertY = other.invertY;
        deadZone = other.deadZone;
        triggerDeadZone = other.triggerDeadZone;
        responseCurve = other.responseCurve;
        sprintToggle = other.sprintToggle;
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }
}

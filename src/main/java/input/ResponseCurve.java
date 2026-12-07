package input;

/**
 * The response curve applied to a stick's magnitude after
 * the dead zone (Chapter 06 §6.5), selectable per profile.
 * The curve shapes how a small deflection feels: linear is
 * the default, a power above 1 gives finer small movements,
 * a power below 1 a twitchier feel.
 */
public enum ResponseCurve {

    /** No curve: the magnitude passes through unchanged. */
    LINEAR("linear") {
        @Override
        public float apply(float magnitude) {
            return magnitude;
        }
    },
    /** {@code mag^1.5}: finer small movements. */
    POWER_1_5("power_1.5") {
        @Override
        public float apply(float magnitude) {
            return (float) Math.pow(magnitude, 1.5);
        }
    },
    /** {@code mag^0.8}: a twitchier feel. */
    POWER_0_8("power_0.8") {
        @Override
        public float apply(float magnitude) {
            return (float) Math.pow(magnitude, 0.8);
        }
    };

    private final String jsonName;

    ResponseCurve(String jsonName) {
        this.jsonName = jsonName;
    }

    /** The magnitude after the curve (input 0..1, output 0..1). */
    public abstract float apply(float magnitude);

    /** The name used in settings and profile JSON. */
    public String jsonName() {
        return jsonName;
    }

    /** The curve with this JSON name, or {@link #LINEAR} when unknown. */
    public static ResponseCurve byJsonName(String name) {
        for (ResponseCurve curve : values()) {
            if (curve.jsonName.equalsIgnoreCase(name)) {
                return curve;
            }
        }
        return LINEAR;
    }
}

package scene;

import java.util.List;
import java.util.Objects;

/** Enforces the forward-renderer light limits from Chapter 03 §3.3.1. */
public final class LightBudget {

    public record Entry(String entityName, long entityId, Light light) {
        public Entry {
            Objects.requireNonNull(entityName, "entityName");
            Objects.requireNonNull(light, "light");
        }

        @Override
        public String toString() {
            return "'" + entityName + "' (id " + entityId + ")";
        }
    }

    private LightBudget() {
    }

    public static void validate(List<Entry> lights) {
        Objects.requireNonNull(lights, "lights");
        if (lights.size() > Light.MAX_LIGHTS) {
            throw new IllegalArgumentException("Scene has " + lights.size() + " lights; maximum is "
                    + Light.MAX_LIGHTS + ": " + lights);
        }
        List<Entry> shadowedDirectional = lights.stream()
                .filter(entry -> entry.light().type() == Light.Type.DIRECTIONAL && entry.light().castShadow())
                .toList();
        if (shadowedDirectional.size() > Light.MAX_SHADOWED_DIRECTIONAL_LIGHTS) {
            throw new IllegalArgumentException("Scene has " + shadowedDirectional.size()
                    + " shadowed directional lights; maximum is "
                    + Light.MAX_SHADOWED_DIRECTIONAL_LIGHTS + ": " + shadowedDirectional);
        }
        List<Entry> shadowedSpots = lights.stream()
                .filter(entry -> entry.light().type() == Light.Type.SPOT && entry.light().castShadow())
                .toList();
        if (shadowedSpots.size() > Light.MAX_SHADOWED_SPOT_LIGHTS) {
            throw new IllegalArgumentException("Scene has " + shadowedSpots.size()
                    + " shadowed spot lights; maximum is "
                    + Light.MAX_SHADOWED_SPOT_LIGHTS + ": " + shadowedSpots);
        }
    }
}

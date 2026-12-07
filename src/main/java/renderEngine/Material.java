package renderEngine;

import java.util.Arrays;
import java.util.Objects;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * A PBR material (Chapter 03 §3.4): the metallic-roughness
 * model. A material is data — it never holds a GPU object — so
 * it can be loaded from JSON, edited, and reloaded at runtime
 * without touching the renderer.
 *
 * <p>The material JSON format (Chapter 03 §3.4.1):</p>
 * <pre>
 * {
 *   "format": "material",
 *   "formatVersion": 1,
 *   "name": "steel",
 *   "albedo": [0.56, 0.57, 0.58],
 *   "metallic": 0.9,
 *   "roughness": 0.35,
 *   "alpha": 1.0,
 *   "wetness": 0.0,
 *   "albedoTexture": "textures/checker.png",
 *   "emissive": [0.0, 0.0, 0.0],
 *   "emissiveIntensity": 0.0
 * }
 * </pre>
 * <p>Every field is optional except {@code format} /
 * {@code formatVersion} when present: missing fields take the
 * defaults below. {@code albedo} and {@code emissive} are
 * written in sRGB — the values a colour picker shows — and are
 * decoded to linear when the material is parsed, because the
 * lighting maths runs in linear space (Chapter 03 §3.7).
 * {@code albedoTexture} is an asset id (a path under
 * {@code assets/}, e.g. {@code textures/checker.png}); when it
 * is absent the material is untextured and the albedo colour is
 * used on its own. {@code alpha} below 1 makes the material
 * transparent: it draws after the opaque pass, sorted back to
 * front, with blending on and depth writes off.</p>
 *
 * <p>{@code wetness} (Chapter 03 §3.2.3) is how wet the surface
 * is, 0 (dry) to 1 (soaked): a wet surface is darker and
 * smoother — the shader lowers the roughness and darkens the
 * albedo as wetness rises. The value in the file is the
 * material's own wetness; the weather (Chapter 21) raises it
 * further at runtime — see
 * {@link PbrRenderer#setWeatherWetness(float)} — but the field
 * itself lives on the material, so a puddle material can be wet
 * even on a dry day.</p>
 */
public final class Material {

    /** The built-in white material: albedo 1, dielectric, fully rough — the Phase 1 default. */
    public static final Material WHITE = new Material("white",
            new float[]{1, 1, 1}, 0.0f, 1.0f, 1.0f, 0.0f, null, new float[]{0, 0, 0}, 0.0f);

    /**
     * The missing-material fallback: magenta, fully rough. A
     * magenta surface in the scene means "the material id in
     * the scene file does not exist" — the same rule as the
     * magenta cube for a missing mesh (Chapter 03 §3.4.1).
     */
    public static final Material MAGENTA = new Material("magenta",
            new float[]{1, 0, 1}, 0.0f, 1.0f, 1.0f, 0.0f, null, new float[]{0, 0, 0}, 0.0f);

    /**
     * The built-in orange material: a saturated orange, fully
     * rough — the default scene's triangle, so it reads against
     * the editor's dark sky (2026-12-07 editor UI review,
     * finding 7: the white triangle was 9 RGB steps from its
     * background). Orange against dark blue is the highest
     * contrast the palette offers.
     */
    public static final Material ORANGE = new Material("orange",
            new float[]{1, 0.45f, 0}, 0.0f, 1.0f, 1.0f, 0.0f, null, new float[]{0, 0, 0}, 0.0f);

    private final String name;
    /** Albedo in linear space (decoded from sRGB at parse time). */
    private final float[] albedoLinear;
    private final float metallic;
    private final float roughness;
    private final float alpha;
    private final float wetness;
    /** The albedo texture asset id, or null for an untextured material. */
    private final String albedoTexture;
    /** Emissive colour in linear space. */
    private final float[] emissiveLinear;
    private final float emissiveIntensity;

    /**
     * Builds a material. {@code albedoSrgb} and
     * {@code emissiveSrgb} are sRGB colours (0..1 per channel)
     * and are decoded to linear here; metallic, roughness, alpha
     * and wetness are clamped to 0..1.
     */
    public Material(String name, float[] albedoSrgb, float metallic, float roughness,
                    float alpha, float wetness, String albedoTexture,
                    float[] emissiveSrgb, float emissiveIntensity) {
        this.name = Objects.requireNonNull(name, "name");
        this.albedoLinear = Srgb.toLinear(requireColour(albedoSrgb, "albedo"));
        this.metallic = clamp01(metallic, "metallic");
        this.roughness = clamp01(roughness, "roughness");
        this.alpha = clamp01(alpha, "alpha");
        this.wetness = clamp01(wetness, "wetness");
        this.albedoTexture = albedoTexture == null || albedoTexture.isBlank() ? null : albedoTexture;
        this.emissiveLinear = Srgb.toLinear(requireColour(emissiveSrgb, "emissive"));
        this.emissiveIntensity = Math.max(0, emissiveIntensity);
    }

    private static float[] requireColour(float[] colour, String field) {
        if (colour == null || colour.length != 3) {
            throw new IllegalArgumentException("Material " + field + " must be 3 floats [r, g, b]");
        }
        return colour.clone();
    }

    private static float clamp01(float value, String field) {
        if (value < 0 || value > 1) {
            throw new IllegalArgumentException("Material " + field + " must be 0..1, got " + value);
        }
        return value;
    }

    /**
     * Parses a material from its JSON text. Unknown fields are
     * ignored; missing fields take the defaults (white albedo,
     * dielectric, roughness 0.5, opaque, dry, untextured, no
     * emission). A malformed document throws
     * {@link IllegalArgumentException} with the reason.
     */
    public static Material fromJson(String json) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper =
                    new com.fasterxml.jackson.databind.ObjectMapper();
            JsonNode root = mapper.readTree(json);
            return fromJson(root);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalArgumentException("Material is not valid JSON: " + e.getMessage(), e);
        }
    }

    /** Parses a material from a parsed JSON document. */
    public static Material fromJson(JsonNode root) {
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("Material must be a JSON object");
        }
        JsonNode format = root.get("format");
        if (format != null && !format.isNull() && !"material".equals(format.asText())) {
            throw new IllegalArgumentException("Material format must be \"material\", found: " + format);
        }
        JsonNode version = root.get("formatVersion");
        if (version != null && !version.isNull() && (!version.isIntegralNumber() || version.intValue() != 1)) {
            throw new IllegalArgumentException("Material formatVersion must be 1, found: " + version);
        }
        String name = textField(root, "name", "unnamed");
        float[] albedo = colourField(root, "albedo", new float[]{1, 1, 1});
        float metallic = numberField(root, "metallic", 0.0f);
        float roughness = numberField(root, "roughness", 0.5f);
        float alpha = numberField(root, "alpha", 1.0f);
        float wetness = numberField(root, "wetness", 0.0f);
        JsonNode textureNode = root.get("albedoTexture");
        String albedoTexture = textureNode != null && textureNode.isTextual() && !textureNode.asText().isBlank()
                ? textureNode.asText() : null;
        float[] emissive = colourField(root, "emissive", new float[]{0, 0, 0});
        float emissiveIntensity = numberField(root, "emissiveIntensity", 0.0f);
        return new Material(name, albedo, metallic, roughness, alpha, wetness, albedoTexture,
                emissive, emissiveIntensity);
    }

    private static String textField(JsonNode root, String field, String fallback) {
        JsonNode node = root.get(field);
        return node != null && node.isTextual() ? node.asText() : fallback;
    }

    private static float numberField(JsonNode root, String field, float fallback) {
        JsonNode node = root.get(field);
        return node != null && node.isNumber() ? node.floatValue() : fallback;
    }

    private static float[] colourField(JsonNode root, String field, float[] fallback) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray() || node.size() != 3) {
            return fallback.clone();
        }
        float[] colour = new float[3];
        for (int i = 0; i < 3; i++) {
            JsonNode element = node.get(i);
            colour[i] = element != null && element.isNumber() ? element.floatValue() : fallback[i];
        }
        return colour;
    }

    public String name() {
        return name;
    }

    /** The albedo in linear space (decoded from sRGB at parse time). */
    public float[] albedoLinear() {
        return albedoLinear.clone();
    }

    public float metallic() {
        return metallic;
    }

    public float roughness() {
        return roughness;
    }

    public float alpha() {
        return alpha;
    }

    /** True when the material is transparent (alpha below 1): it draws in the transparent pass. */
    public boolean isTransparent() {
        return alpha < 1.0f;
    }

    /** How wet the surface is on its own, 0 (dry) to 1 (soaked). */
    public float wetness() {
        return wetness;
    }

    /** The albedo texture asset id, or null for an untextured material. */
    public String albedoTexture() {
        return albedoTexture;
    }

    /** The emissive colour in linear space. */
    public float[] emissiveLinear() {
        return emissiveLinear.clone();
    }

    public float emissiveIntensity() {
        return emissiveIntensity;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Material material
                && name.equals(material.name)
                && Arrays.equals(albedoLinear, material.albedoLinear)
                && Float.compare(metallic, material.metallic) == 0
                && Float.compare(roughness, material.roughness) == 0
                && Float.compare(alpha, material.alpha) == 0
                && Float.compare(wetness, material.wetness) == 0
                && Objects.equals(albedoTexture, material.albedoTexture)
                && Arrays.equals(emissiveLinear, material.emissiveLinear)
                && Float.compare(emissiveIntensity, material.emissiveIntensity) == 0;
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(name, metallic, roughness, alpha, wetness, albedoTexture, emissiveIntensity);
        result = 31 * result + Arrays.hashCode(albedoLinear);
        result = 31 * result + Arrays.hashCode(emissiveLinear);
        return result;
    }

    @Override
    public String toString() {
        return "Material{name='" + name + "', metallic=" + metallic + ", roughness=" + roughness
                + ", alpha=" + alpha + ", wetness=" + wetness + ", albedoTexture=" + albedoTexture + "}";
    }
}

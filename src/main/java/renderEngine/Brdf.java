package renderEngine;

/**
 * The Cook-Torrance BRDF pieces (Chapter 03 §3.4.2), on the CPU
 * so they can be unit-tested against known values. The shader
 * implements the same functions in GLSL; the two must agree —
 * if a value here disagrees with the shader, one of them is
 * wrong, and the test suite catches it by comparing both
 * against the same reference numbers.
 *
 * <p>The model: a microfacet BRDF with a GGX normal
 * distribution, a Schlick-GGX geometry term (Smith's method,
 * direct lighting form) and a Schlick Fresnel term. The diffuse
 * term is Lambertian, scaled by (1 − metallic) — a metal has no
 * diffuse reflection. All inputs are linear-space values.</p>
 */
public final class Brdf {

    private Brdf() {
    }

    /**
     * GGX / Trowbridge-Reitz normal distribution: how many
     * microfacets are aligned with the half-vector. {@code nDotH}
     * is the cosine between the surface normal and the half-vector,
     * {@code roughness} is 0..1.
     */
    public static float distributionGgx(float nDotH, float roughness) {
        float a = roughness * roughness;
        float a2 = a * a;
        float nDotH2 = nDotH * nDotH;
        float denom = nDotH2 * (a2 - 1.0f) + 1.0f;
        return a2 / (float) (Math.PI * denom * denom);
    }

    /**
     * Schlick-GGX geometry term for one direction (view or
     * light). {@code nDotV} is the cosine between the normal and
     * the direction, {@code roughness} is 0..1.
     */
    public static float geometrySchlickGgx(float nDotV, float roughness) {
        float r = roughness + 1.0f;
        float k = (r * r) / 8.0f;
        return nDotV / (nDotV * (1.0f - k) + k);
    }

    /** Smith's method: the geometry term for both directions multiplied. */
    public static float geometrySmith(float nDotV, float nDotL, float roughness) {
        return geometrySchlickGgx(nDotV, roughness) * geometrySchlickGgx(nDotL, roughness);
    }

    /**
     * Schlick's Fresnel approximation: the fraction of light
     * reflected at a given angle. {@code cosTheta} is the cosine
     * between the view direction and the half-vector, and
     * {@code f0} is the base reflectivity at normal incidence
     * (0.04 for a dielectric, the albedo for a metal).
     */
    public static float fresnelSchlick(float cosTheta, float f0) {
        float m = 1.0f - cosTheta;
        float m5 = m * m * m * m * m;
        return f0 + (1.0f - f0) * m5;
    }
}

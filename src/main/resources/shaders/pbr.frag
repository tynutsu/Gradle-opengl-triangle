// PBR fragment shader (Chapter 03 §3.4): the metallic-roughness
// model with a Cook-Torrance BRDF — GGX normal distribution,
// Schlick-GGX geometry (Smith's method) and Schlick Fresnel.
// A shader body, not a complete file: the backend's GLSL dialect
// prepends the #version line (and the precision lines on GLES).
//
// Lighting in Issue 08 is one fixed directional light (the
// stand-in sun) plus a dim ambient fill. Real lights, shadows
// and image-based lighting are Issue 09.
//
// Colour spaces (Chapter 03 §3.7): the albedo texture is
// uploaded as SRGB8_ALPHA8, so texture() already returns linear
// values — the shader must NOT decode the sample again. The
// albedo uniform is decoded from sRGB to linear on the CPU
// (renderEngine.Srgb). The output is linear; the framebuffer
// converts it to sRGB (GL_FRAMEBUFFER_SRGB, enabled by the
// renderer), so the shader must NOT encode it either. Decoding
// or encoding twice is the classic washed-out look.
//
// Wetness (Chapter 03 §3.2.3): a wet surface is darker and
// smoother. The shader lowers the roughness and darkens the
// albedo as wetness rises, and raises the Fresnel base a little
// — water on the surface reflects more at grazing angles.

in vec3 vWorldPosition;
in vec3 vNormal;
in vec2 vUv;

uniform vec3 uAlbedo;
uniform float uMetallic;
uniform float uRoughness;
uniform float uAlpha;
uniform float uWetness;
uniform vec3 uEmissive;
uniform float uEmissiveIntensity;
uniform sampler2D uAlbedoMap;
uniform int uUseAlbedoMap;

uniform vec3 uLightDirection;
uniform vec3 uLightColour;
uniform float uLightIntensity;
uniform vec3 uAmbientColour;
uniform vec3 uCameraPosition;

out vec4 fragColor;

const float PI = 3.14159265359;

// GGX / Trowbridge-Reitz normal distribution (renderEngine.Brdf).
float distributionGgx(vec3 normal, vec3 halfVector, float roughness) {
    float a = roughness * roughness;
    float a2 = a * a;
    float nDotH = max(dot(normal, halfVector), 0.0);
    float nDotH2 = nDotH * nDotH;
    float denom = nDotH2 * (a2 - 1.0) + 1.0;
    return a2 / (PI * denom * denom);
}

// Schlick-GGX geometry term for one direction (renderEngine.Brdf).
float geometrySchlickGgx(float nDotV, float roughness) {
    float r = roughness + 1.0;
    float k = (r * r) / 8.0;
    return nDotV / (nDotV * (1.0 - k) + k);
}

// Smith's method: both directions (renderEngine.Brdf).
float geometrySmith(vec3 normal, vec3 viewDir, vec3 lightDir, float roughness) {
    float nDotV = max(dot(normal, viewDir), 0.0);
    float nDotL = max(dot(normal, lightDir), 0.0);
    return geometrySchlickGgx(nDotV, roughness) * geometrySchlickGgx(nDotL, roughness);
}

// Schlick's Fresnel approximation (renderEngine.Brdf).
vec3 fresnelSchlick(float cosTheta, vec3 f0) {
    return f0 + (1.0 - f0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

void main() {
    vec3 albedo = uAlbedo;
    if (uUseAlbedoMap == 1) {
        albedo *= texture(uAlbedoMap, vUv).rgb;
    }

    // Wetness darkens the albedo and smooths the surface.
    float roughness = uRoughness * (1.0 - 0.8 * uWetness);
    albedo *= (1.0 - 0.4 * uWetness);

    vec3 normal = normalize(vNormal);
    vec3 viewDir = normalize(uCameraPosition - vWorldPosition);
    vec3 lightDir = normalize(-uLightDirection);
    vec3 halfVector = normalize(lightDir + viewDir);

    float nDotL = max(dot(normal, lightDir), 0.0);

    // F0: 0.04 for a dielectric, the albedo for a metal. Water on
    // the surface lifts the base reflectivity a little.
    vec3 f0 = mix(vec3(0.04), albedo, uMetallic);
    f0 = mix(f0, vec3(0.06), uWetness * (1.0 - uMetallic));

    float ndf = distributionGgx(normal, halfVector, roughness);
    float geometry = geometrySmith(normal, viewDir, lightDir, roughness);
    vec3 fresnel = fresnelSchlick(max(dot(halfVector, viewDir), 0.0), f0);

    vec3 numerator = ndf * geometry * fresnel;
    float denominator = 4.0 * max(dot(normal, viewDir), 0.0) * nDotL + 0.0001;
    vec3 specular = numerator / denominator;

    // A metal has no diffuse reflection; a dielectric reflects
    // diffusely in proportion to what Fresnel does not reflect.
    vec3 kd = (vec3(1.0) - fresnel) * (1.0 - uMetallic);
    vec3 diffuse = kd * albedo / PI;

    vec3 radiance = uLightColour * uLightIntensity;
    vec3 colour = (diffuse + specular) * radiance * nDotL;
    colour += albedo * uAmbientColour;
    colour += uEmissive * uEmissiveIntensity;

    fragColor = vec4(colour, uAlpha);
}

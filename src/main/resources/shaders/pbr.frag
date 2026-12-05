// Metallic-roughness PBR with direct lights, split-sum environment
// response (Karis, Real Shading in Unreal Engine 4, 2013), PCF
// shadows and exponential height fog. The shader body is shared by
// desktop GLSL 330 and GLES 300.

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
uniform vec3 uCameraPosition;

struct LightData {
    int type;
    vec3 position;
    vec3 direction;
    vec3 colour;
    float intensity;
    float range;
    float innerConeCos;
    float outerConeCos;
    int shadowMapIndex;
    mat4 shadowMatrix;
};
uniform int uLightCount;
uniform LightData uLights[16];
uniform sampler2D uShadowMaps[5];
uniform float uShadowTexelSizes[5];
uniform sampler2D uBrdfLut;
uniform sampler2D uIrradianceMap;

uniform vec3 uSkyZenith;
uniform vec3 uSkyHorizon;
uniform int uFogEnabled;
uniform vec3 uFogColour;
uniform float uFogDensity;
uniform float uFogHeightFalloff;
uniform float uFogBaseHeight;

out vec4 fragColor;

const float PI = 3.14159265359;

float distributionGgx(vec3 normal, vec3 halfVector, float roughness) {
    float a = roughness * roughness;
    float a2 = a * a;
    float nDotH = max(dot(normal, halfVector), 0.0);
    float nDotH2 = nDotH * nDotH;
    float denom = nDotH2 * (a2 - 1.0) + 1.0;
    return a2 / max(PI * denom * denom, 0.000001);
}

float geometrySchlickGgx(float nDotV, float roughness) {
    float r = roughness + 1.0;
    float k = (r * r) / 8.0;
    return nDotV / max(nDotV * (1.0 - k) + k, 0.000001);
}

float geometrySmith(vec3 normal, vec3 viewDir, vec3 lightDir, float roughness) {
    float nDotV = max(dot(normal, viewDir), 0.0);
    float nDotL = max(dot(normal, lightDir), 0.0);
    return geometrySchlickGgx(nDotV, roughness) * geometrySchlickGgx(nDotL, roughness);
}

vec3 fresnelSchlick(float cosTheta, vec3 f0) {
    return f0 + (1.0 - f0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

vec3 fresnelSchlickRoughness(float cosTheta, vec3 f0, float roughness) {
    return f0 + (max(vec3(1.0 - roughness), f0) - f0)
            * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

float shadowDepth(int mapIndex, vec2 uv) {
    if (mapIndex == 0) return texture(uShadowMaps[0], uv).r;
    if (mapIndex == 1) return texture(uShadowMaps[1], uv).r;
    if (mapIndex == 2) return texture(uShadowMaps[2], uv).r;
    if (mapIndex == 3) return texture(uShadowMaps[3], uv).r;
    if (mapIndex == 4) return texture(uShadowMaps[4], uv).r;
    return 1.0;
}

float shadowVisibility(LightData light, vec3 normal, vec3 lightDir) {
    int mapIndex = light.shadowMapIndex;
    if (mapIndex < 0) {
        return 1.0;
    }
    vec4 projected = light.shadowMatrix * vec4(vWorldPosition, 1.0);
    vec3 coordinate = projected.xyz / projected.w * 0.5 + 0.5;
    if (coordinate.x <= 0.0 || coordinate.x >= 1.0
            || coordinate.y <= 0.0 || coordinate.y >= 1.0
            || coordinate.z <= 0.0 || coordinate.z >= 1.0) {
        return 1.0;
    }
    float normalBias = max(0.00005, 0.0007 * (1.0 - max(dot(normal, lightDir), 0.0)));
    float compareDepth = coordinate.z - normalBias;
    float texel = uShadowTexelSizes[mapIndex];
    float visibility = 0.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            float storedDepth = shadowDepth(mapIndex,
                    coordinate.xy + vec2(float(x), float(y)) * texel);
            visibility += compareDepth <= storedDepth ? 1.0 : 0.0;
        }
    }
    return visibility / 9.0;
}

vec3 directLight(LightData light, vec3 normal, vec3 viewDir,
                 vec3 albedo, float metallic, float roughness, vec3 f0) {
    vec3 lightDir;
    float attenuation = 1.0;
    if (light.type == 0) {
        lightDir = normalize(-light.direction);
    } else {
        vec3 toLight = light.position - vWorldPosition;
        float distanceToLight = length(toLight);
        if (distanceToLight >= light.range || distanceToLight <= 0.0001) {
            return vec3(0.0);
        }
        lightDir = toLight / distanceToLight;
        float rangeFade = 1.0 - smoothstep(light.range * 0.9, light.range, distanceToLight);
        attenuation = rangeFade * rangeFade / (1.0 + distanceToLight * distanceToLight);
        if (light.type == 2) {
            float cone = dot(normalize(light.direction), -lightDir);
            attenuation *= smoothstep(light.outerConeCos, light.innerConeCos, cone);
        }
    }

    float nDotL = max(dot(normal, lightDir), 0.0);
    if (nDotL <= 0.0) {
        return vec3(0.0);
    }
    vec3 halfVector = normalize(lightDir + viewDir);
    vec3 fresnel = fresnelSchlick(max(dot(halfVector, viewDir), 0.0), f0);
    float ndf = distributionGgx(normal, halfVector, roughness);
    float geometry = geometrySmith(normal, viewDir, lightDir, roughness);
    vec3 specular = ndf * geometry * fresnel
            / max(4.0 * max(dot(normal, viewDir), 0.0) * nDotL, 0.0001);
    vec3 kd = (vec3(1.0) - fresnel) * (1.0 - metallic);
    vec3 diffuse = kd * albedo / PI;
    float shadow = shadowVisibility(light, normal, lightDir);
    return (diffuse + specular) * light.colour * light.intensity
            * attenuation * nDotL * shadow;
}

vec3 skyRadiance(vec3 direction, float roughness) {
    float height = smoothstep(-0.2, 0.7, direction.y);
    vec3 sharpSky = mix(uSkyHorizon, uSkyZenith, height);
    vec3 averageSky = mix(uSkyHorizon, uSkyZenith, 0.65);
    return mix(sharpSky, averageSky, roughness * roughness);
}

void main() {
    vec3 albedo = uAlbedo;
    if (uUseAlbedoMap == 1) {
        albedo *= texture(uAlbedoMap, vUv).rgb;
    }
    float wetness = clamp(uWetness, 0.0, 1.0);
    float roughness = clamp(uRoughness * (1.0 - 0.8 * wetness), 0.045, 1.0);
    albedo *= 1.0 - 0.4 * wetness;

    vec3 normal = normalize(vNormal);
    vec3 viewDir = normalize(uCameraPosition - vWorldPosition);
    float nDotV = max(dot(normal, viewDir), 0.0);
    vec3 f0 = mix(vec3(0.04), albedo, uMetallic);
    f0 = mix(f0, vec3(0.06), wetness * (1.0 - uMetallic));

    vec3 colour = uEmissive * uEmissiveIntensity;
    for (int i = 0; i < uLightCount; i++) {
        colour += directLight(uLights[i], normal, viewDir, albedo, uMetallic, roughness, f0);
    }

    vec3 fresnel = fresnelSchlickRoughness(nDotV, f0, roughness);
    vec3 kd = (vec3(1.0) - fresnel) * (1.0 - uMetallic);
    vec2 irradianceUv = vec2(atan(normal.z, normal.x) / (2.0 * PI) + 0.5,
            clamp(asin(clamp(normal.y, -1.0, 1.0)) / PI + 0.5, 0.001, 0.999));
    vec3 irradiance = texture(uIrradianceMap, irradianceUv).rgb;
    vec3 reflection = reflect(-viewDir, normal);
    vec3 prefiltered = skyRadiance(reflection, roughness);
    vec2 brdfUv = clamp(vec2(nDotV, roughness), vec2(0.001), vec2(0.999));
    vec2 brdf = texture(uBrdfLut, brdfUv).rg;
    colour += kd * albedo * irradiance;
    colour += prefiltered * (f0 * brdf.x + brdf.y);

    if (uFogEnabled == 1) {
        float viewDistance = length(uCameraPosition - vWorldPosition);
        float heightDensity = uFogDensity
                * exp(-uFogHeightFalloff * max(vWorldPosition.y - uFogBaseHeight, 0.0));
        float transmittance = exp2(-heightDensity * viewDistance * 1.442695);
        colour = mix(uFogColour, colour, transmittance);
    }
    fragColor = vec4(colour, uAlpha);
}

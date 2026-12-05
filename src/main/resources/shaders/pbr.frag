// Metallic-roughness PBR with direct lights and diffuse irradiance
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
uniform sampler2D uIrradianceMap;
const int MAX_PROBES = 8;
const int SH_COEFFICIENT_COUNT = 9;
uniform int uProbeCount;
uniform vec3 uProbePositions[MAX_PROBES];
uniform float uProbeRadii[MAX_PROBES];
uniform vec3 uProbeCoefficients[MAX_PROBES * SH_COEFFICIENT_COUNT];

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

float shBasis(int coefficient, vec3 direction) {
    if (coefficient == 0) return 0.282095;
    if (coefficient == 1) return 0.488603 * direction.y;
    if (coefficient == 2) return 0.488603 * direction.z;
    if (coefficient == 3) return 0.488603 * direction.x;
    if (coefficient == 4) return 1.092548 * direction.x * direction.y;
    if (coefficient == 5) return 1.092548 * direction.y * direction.z;
    if (coefficient == 6) return 0.315392 * (3.0 * direction.z * direction.z - 1.0);
    if (coefficient == 7) return 1.092548 * direction.x * direction.z;
    return 0.546274 * (direction.x * direction.x - direction.y * direction.y);
}

vec3 probeIrradiance(int probeIndex, vec3 normal) {
    vec3 irradiance = vec3(0.0);
    for (int coefficient = 0; coefficient < SH_COEFFICIENT_COUNT; coefficient++) {
        irradiance += uProbeCoefficients[probeIndex * SH_COEFFICIENT_COUNT + coefficient]
                * shBasis(coefficient, normal);
    }
    return max(irradiance, vec3(0.0));
}

vec3 blendedIrradiance(vec3 normal, vec3 worldPosition, vec3 globalIrradiance) {
    float totalWeight = 0.0;
    for (int i = 0; i < uProbeCount; i++) {
        float distanceToProbe = length(worldPosition - uProbePositions[i]);
        float influence = clamp(1.0 - distanceToProbe / uProbeRadii[i], 0.0, 1.0);
        totalWeight += influence * influence;
    }
    float probeScale = totalWeight > 1.0 ? 1.0 / totalWeight : 1.0;
    float globalWeight = totalWeight > 1.0 ? 0.0 : 1.0 - totalWeight;
    vec3 irradiance = globalIrradiance * globalWeight;
    for (int i = 0; i < uProbeCount; i++) {
        float distanceToProbe = length(worldPosition - uProbePositions[i]);
        float influence = clamp(1.0 - distanceToProbe / uProbeRadii[i], 0.0, 1.0);
        float weight = influence * influence * probeScale;
        irradiance += probeIrradiance(i, normal) * weight;
    }
    return irradiance;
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
    irradiance = blendedIrradiance(normal, vWorldPosition, irradiance);
    colour += kd * albedo * irradiance;

    if (uFogEnabled == 1) {
        float viewDistance = length(uCameraPosition - vWorldPosition);
        float heightDensity = uFogDensity
                * exp(-uFogHeightFalloff * max(vWorldPosition.y - uFogBaseHeight, 0.0));
        float transmittance = exp2(-heightDensity * viewDistance * 1.442695);
        colour = mix(uFogColour, colour, transmittance);
    }
    fragColor = vec4(colour, uAlpha);
}

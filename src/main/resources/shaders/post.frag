in vec2 vUv;

uniform sampler2D uSceneTexture;
uniform vec3 uTexelSize;
uniform float uExposure;
uniform int uBloomEnabled;
uniform int uVignetteEnabled;
uniform int uFxaaEnabled;

out vec4 fragColor;

float luminance(vec3 colour) {
    return dot(colour, vec3(0.299, 0.587, 0.114));
}

vec3 bloom(vec2 uv) {
    vec2 stepSize = uTexelSize.xy * 2.0;
    vec3 sum = vec3(0.0);
    float totalWeight = 0.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            float weight = (x == 0 && y == 0) ? 4.0
                    : ((x == 0 || y == 0) ? 2.0 : 1.0);
            vec3 sampleColour = texture(
                    uSceneTexture, uv + vec2(float(x), float(y)) * stepSize).rgb;
            sum += max(sampleColour - vec3(1.0), vec3(0.0)) * weight;
            totalWeight += weight;
        }
    }
    return sum / totalWeight;
}

vec3 fxaa(vec2 uv, vec3 centre) {
    vec2 pixel = uTexelSize.xy;
    vec3 north = texture(uSceneTexture, uv + vec2(0.0, pixel.y)).rgb;
    vec3 south = texture(uSceneTexture, uv - vec2(0.0, pixel.y)).rgb;
    vec3 east = texture(uSceneTexture, uv + vec2(pixel.x, 0.0)).rgb;
    vec3 west = texture(uSceneTexture, uv - vec2(pixel.x, 0.0)).rgb;
    float minimumLuma = min(luminance(centre),
            min(min(luminance(north), luminance(south)), min(luminance(east), luminance(west))));
    float maximumLuma = max(luminance(centre),
            max(max(luminance(north), luminance(south)), max(luminance(east), luminance(west))));
    if (maximumLuma - minimumLuma < max(0.0312, maximumLuma * 0.125)) {
        return centre;
    }
    return (centre * 4.0 + north + south + east + west) / 8.0;
}

vec3 acesToneMap(vec3 colour) {
    const float a = 2.51;
    const float b = 0.03;
    const float c = 2.43;
    const float d = 0.59;
    const float e = 0.14;
    return clamp((colour * (a * colour + b)) / (colour * (c * colour + d) + e),
            0.0, 1.0);
}

void main() {
    vec3 colour = texture(uSceneTexture, vUv).rgb;
    if (uBloomEnabled == 1) {
        colour += bloom(vUv) * 0.75;
    }
    if (uFxaaEnabled == 1) {
        colour = fxaa(vUv, colour);
    }
    if (uVignetteEnabled == 1) {
        float radius = length((vUv - vec2(0.5)) * 1.4142);
        colour *= 1.0 - smoothstep(0.3, 0.95, radius) * 0.55;
    }
    fragColor = vec4(acesToneMap(max(colour, vec3(0.0)) * uExposure), 1.0);
}

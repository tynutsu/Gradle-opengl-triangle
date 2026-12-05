in vec2 vNdc;

uniform vec3 uSkyZenith;
uniform vec3 uSkyHorizon;
uniform vec3 uSunDirection;
uniform vec3 uSunColour;
uniform int uSunEnabled;
uniform vec3 uCameraForward;
uniform vec3 uCameraRight;
uniform vec3 uCameraUp;
uniform float uAspect;
uniform float uTanHalfFov;

out vec4 fragColor;

void main() {
    vec3 ray = normalize(uCameraForward
            + uCameraRight * vNdc.x * uAspect * uTanHalfFov
            + uCameraUp * vNdc.y * uTanHalfFov);
    float horizonBlend = smoothstep(-0.2, 0.7, ray.y);
    vec3 colour = mix(uSkyHorizon, uSkyZenith, horizonBlend);
    if (uSunEnabled == 1) {
        float sunCosine = dot(ray, normalize(-uSunDirection));
        float disc = smoothstep(0.99975, 0.9999, sunCosine);
        float glow = pow(max(sunCosine, 0.0), 96.0) * 0.2;
        colour += uSunColour * (disc + glow);
    }
    fragColor = vec4(colour, 1.0);
}

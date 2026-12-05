in vec2 vUv;

uniform sampler2D uFontAtlas;
uniform vec3 uColour;

out vec4 fragColor;

void main() {
    float distance = texture(uFontAtlas, vUv).r;
    float smoothing = max(fwidth(distance), 1.0 / 255.0);
    float coverage = smoothstep(0.5 - smoothing, 0.5 + smoothing, distance);
    if (coverage <= 0.0) {
        discard;
    }
    fragColor = vec4(uColour, coverage);
}

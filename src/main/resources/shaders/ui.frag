in vec2 vUv;

uniform vec3 uColour;
uniform float uAlpha;

out vec4 fragColor;

void main() {
    fragColor = vec4(uColour, uAlpha);
}

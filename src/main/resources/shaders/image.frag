in vec2 vUv;

uniform sampler2D uImage;

out vec4 fragColor;

void main() {
    fragColor = texture(uImage, vUv);
}

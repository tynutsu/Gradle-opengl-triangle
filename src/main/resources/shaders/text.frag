in vec2 vUv;

uniform sampler2D uFontAtlas;
uniform vec3 uColour;
/* The SDF smoothing width, as a fraction of the full transition:
 * the atlas is baked at 42 px, so UI text rendered at 14 px
 * minifies 3x and the fwidth-based smoothing is 3x too wide —
 * the smudged text in the 2026-12-07 editor review. The UI
 * renderer sets sizePx / 42 (clamped); world-space text sets 1.
 * Every user of this shader must set it: an unset uniform is 0,
 * which would make every edge a hard aliasing step. */
uniform float uSmoothScale;

out vec4 fragColor;

void main() {
    float distance = texture(uFontAtlas, vUv).r;
    float smoothing = max(fwidth(distance), 1.0 / 255.0) * uSmoothScale;
    float coverage = smoothstep(0.5 - smoothing, 0.5 + smoothing, distance);
    if (coverage <= 0.0) {
        discard;
    }
    fragColor = vec4(uColour, coverage);
}

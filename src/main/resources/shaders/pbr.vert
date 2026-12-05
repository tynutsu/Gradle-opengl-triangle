// PBR vertex shader (Chapter 03 §3.4). A shader body, not a complete
// file: the backend's GLSL dialect prepends the #version line (and
// the precision lines on GLES), so this body compiles on desktop
// OpenGL 3.3 core and on OpenGL ES 3.0 unchanged.
//
// Attribute locations are fixed by constants.AttributeList:
// 0 = position, 1 = normal, 2 = UV.
//
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uView;
uniform mat4 uProjection;
uniform mat3 uNormalMatrix;

out vec3 vWorldPosition;
out vec3 vNormal;
out vec2 vUv;

void main() {
    vec4 world = uModel * vec4(aPosition, 1.0);
    vWorldPosition = world.xyz;
    vNormal = uNormalMatrix * aNormal;
    vUv = aUv;
    gl_Position = uProjection * uView * world;
}

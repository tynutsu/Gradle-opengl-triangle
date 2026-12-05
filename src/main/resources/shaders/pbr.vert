// PBR vertex shader (Chapter 03 §3.4). A shader body, not a complete
// file: the backend's GLSL dialect prepends the #version line (and
// the precision lines on GLES), so this body compiles on desktop
// OpenGL 3.3 core and on OpenGL ES 3.0 unchanged.
//
// Attribute locations are fixed by constants.AttributeList:
// 0 = position, 1 = normal, 2 = UV.
//
// The normal matrix is the upper 3x3 of the model matrix. That is
// exact for the uniform scales the reference scenes use; a
// non-uniformly scaled mesh gets slightly wrong normals until the
// inverse-transpose normal matrix uniform arrives (Issue 09).

layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uModel;
uniform mat4 uView;
uniform mat4 uProjection;

out vec3 vWorldPosition;
out vec3 vNormal;
out vec2 vUv;

void main() {
    vec4 world = uModel * vec4(aPosition, 1.0);
    vWorldPosition = world.xyz;
    vNormal = mat3(uModel) * aNormal;
    vUv = aUv;
    gl_Position = uProjection * uView * world;
}

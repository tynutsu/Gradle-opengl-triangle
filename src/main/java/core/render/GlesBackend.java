package core.render;

import java.nio.ByteBuffer;
import java.util.Map;

/**
 * The GLES backend: {@code #version 300 es}, for Chapter 18's
 * Android port (Issue 36).
 *
 * <p>Spike Issue 03: this class is deliberately <em>not</em> a
 * working backend yet, and it does not pretend to be one. What it
 * proves, today, is the shader-version half of the split: its
 * dialect ({@code #version 300 es} + precision lines) prepares the
 * same shader bodies as the desktop backend, differing only in the
 * header — see {@code RenderBackendTest}. What it cannot do in this
 * sandbox, and says so by throwing, is everything that needs a real
 * OpenGL ES context:</p>
 * <ul>
 *   <li>LWJGL has no GLES bindings on the project's classpath
 *       (only {@code lwjgl-opengl} for desktop GL), and there is
 *       no EGL/GLES runtime in this sandbox at all — no
 *       {@code libEGL}/{@code libGLESv2}, no ES-capable context
 *       to create.</li>
 *   <li>The ES shader pair therefore could not be compiled on a
 *       real ES compiler here (no glslangValidator in the sandbox
 *       either — {@code apt} has no glslang package in its current
 *       lists). The ES source is verified at the source level only:
 *       same body, ES header, no construct outside GLSL ES 3.00.</li>
 *   <li>Real ES compilation and a rendered triangle on a real
 *       Android device are Issue 36's acceptance test, not this
 *       spike's. Until then, every GL-calling method here throws
 *       {@code UnsupportedOperationException} naming Issue 36,
 *       instead of failing silently or half-working.</li>
 * </ul>
 *
 * <p>The one thing callers <em>can</em> rely on today:
 * {@link #glslDialect()} and the source preparation it enables are
 * real and tested — Issue 08's renderer can already write its
 * shaders once and ask either backend for the compilable source.</p>
 */
public class GlesBackend implements RenderBackend {

    private static final String NOT_IMPLEMENTED =
            "No GLES context on this platform — the GLES backend is "
            + "implemented in Issue 36 on a real Android device";

    @Override
    public BackendKind kind() {
        return BackendKind.GLES;
    }

    @Override
    public GlslDialect glslDialect() {
        return GlslDialect.GLES_300_ES;
    }

    /** Prepares a shader body for GLSL ES 3.00 without needing a context. */
    public String prepareShaderSource(ShaderStage stage, String shaderBody) {
        return glslDialect().prepare(stage, shaderBody);
    }

    @Override
    public Context createContext(int width, int height, String title, boolean visible) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public int compileShader(ShaderStage stage, String shaderBody) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public int linkProgram(int vertexShader, int fragmentShader,
                           Map<String, Integer> attributeLocations) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void useProgram(int program) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void deleteProgram(int program) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setMat4(int program, String name, float[] columnMajorMatrix) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setMat3(int program, String name, float[] columnMajorMatrix) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setInt(int program, String name, int value) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setFloat(int program, String name, float value) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setVec3(int program, String name, float x, float y, float z) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void bindTexture(int texture, int unit) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setDepthTest(boolean enabled) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setDepthMask(boolean write) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setBlending(boolean enabled) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setScissor(int x, int y, int width, int height) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void clearScissor() {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setFramebufferSrgb(boolean enabled) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setCullFace(boolean enabled) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void setPolygonOffset(boolean enabled, float factor, float units) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public ShadowMap createShadowMap(int size) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void beginShadowMap(ShadowMap shadowMap) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void endShadowMap() {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void deleteShadowMap(ShadowMap shadowMap) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public RenderTarget createRenderTarget(int width, int height, int samples, boolean depthBuffer) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void bindRenderTarget(RenderTarget renderTarget) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void bindDefaultFramebuffer(int width, int height) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void resolveRenderTarget(RenderTarget source, RenderTarget destination) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void deleteRenderTarget(RenderTarget renderTarget) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public int uploadTexture(TextureSpec spec, ByteBuffer pixels) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void deleteTexture(int texture) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public int createMesh(MeshData data) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void deleteMesh(int mesh) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void drawMesh(int mesh) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public void clear(float red, float green, float blue, float alpha) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    @Override
    public String versionString() {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }
}

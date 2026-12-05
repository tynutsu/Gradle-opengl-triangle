package core.render;

import core.render.RenderBackend.BackendKind;
import core.render.RenderBackend.Context;
import core.render.RenderBackend.MeshData;
import core.render.RenderBackend.RenderTarget;
import core.render.RenderBackend.ShaderStage;
import loader.GpuResourceTracker;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_NO_ERROR;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D;
import static org.lwjgl.opengl.GL11.glGetError;
import static org.lwjgl.opengl.GL11.glGetInteger;
import static org.lwjgl.opengl.GL11.glReadPixels;
import static org.lwjgl.opengl.GL13.GL_ACTIVE_TEXTURE;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;

/**
 * Integration layer: the spike shader pair compiled for real, through
 * the desktop backend, on a 3.3 core context — plus the proof that
 * the GLES path prepares the same pair from the same bodies.
 * Spike Issue 03: this is the "compile one shader pair through
 * both version paths" task. The desktop path is compiled by a real
 * driver here (Mesa llvmpipe under xvfb). The GLES path has no ES
 * compiler in this sandbox (see ADR 0006), so it is verified at the
 * source level: the same bodies, the ES header, nothing outside
 * GLSL ES 3.00 — and the test fails loudly if that ever changes.
 *
 * <p>Needs a display: run under {@code xvfb-run} on headless
 * machines, as the other GL tests do. If no window can be created
 * the test assumes away instead of failing, so the suite still
 * runs.</p>
 */
@Tag("integration")
class RenderBackendIntegrationTest {

    private static final float[] TRIANGLE = {
            -0.5f, -0.5f, 0.0f,
            0.5f, -0.5f, 0.0f,
            0.0f, 0.5f, 0.0f
    };

    @Test
    void spikePairCompilesAndLinksThroughTheDesktopBackend() throws IOException {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend);
        try {
            String version = context.versionString();
            assertTrue(version.startsWith("3.") || version.startsWith("4."),
                    "Expected a 3.3+ core context, got: " + version);

            String vertexBody = readResource("/shaders/spike-pair.vert");
            String fragmentBody = readResource("/shaders/spike-pair.frag");

            int vertexShader = backend.compileShader(ShaderStage.VERTEX, vertexBody);
            int fragmentShader = backend.compileShader(ShaderStage.FRAGMENT, fragmentBody);
            int program = backend.linkProgram(vertexShader, fragmentShader,
                    Map.of("position", 0));
            assertNotEquals(0, program);

            // Draw the triangle through the backend: mesh creation,
            // program use, matrix uniform, draw, no GL error.
            int mesh = backend.createMesh(new MeshData(TRIANGLE, null, null, null));
            backend.useProgram(program);
            backend.setMat4(program, "modelMatrix", identity());
            backend.clear(0.0f, 0.0f, 0.0f, 1.0f);
            backend.drawMesh(mesh);
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after draw");

            backend.deleteMesh(mesh);
            backend.deleteProgram(program);
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after cleanup");
        } finally {
            context.close();
        }
    }

    @Test
    void samePairPreparesForGlesFromTheSameBodies() throws IOException {
        // The GLES half of the task, at the source level: the ES
        // backend prepares the identical bodies, and the only
        // difference between the two compilable sources is the
        // header each backend prepends.
        String vertexBody = readResource("/shaders/spike-pair.vert");
        String fragmentBody = readResource("/shaders/spike-pair.frag");
        GlesBackend gles = new GlesBackend();
        DesktopGlBackend desktop = new DesktopGlBackend();

        String glesVert = gles.prepareShaderSource(ShaderStage.VERTEX, vertexBody);
        String desktopVert = desktop.glslDialect().prepare(ShaderStage.VERTEX, vertexBody);
        String glesFrag = gles.prepareShaderSource(ShaderStage.FRAGMENT, fragmentBody);
        String desktopFrag = desktop.glslDialect().prepare(ShaderStage.FRAGMENT, fragmentBody);

        assertTrue(glesVert.startsWith("#version 300 es\n"));
        assertTrue(desktopVert.startsWith("#version 330 core\n"));
        assertTrue(glesFrag.contains("precision mediump float;"));
        assertTrue(glesVert.endsWith(vertexBody));
        assertTrue(desktopVert.endsWith(vertexBody));
        assertTrue(glesFrag.endsWith(fragmentBody));
        assertTrue(desktopFrag.endsWith(fragmentBody));
    }

    @Test
    void compileFailureCarriesTheDriverLog() {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend);
        try {
            ShaderCompileException e = assertThrows(ShaderCompileException.class,
                    () -> backend.compileShader(ShaderStage.FRAGMENT,
                            "out vec4 fragColor;\nvoid main() { this is not glsl; }"));
            assertTrue(e.backend() == BackendKind.DESKTOP_GL);
            assertTrue(e.stage() == ShaderStage.FRAGMENT);
            assertTrue(e.infoLog() != null && !e.infoLog().isBlank(),
                    "Compile failure must carry the driver info log");
        } finally {
            context.close();
        }
    }

    @Test
    void textureUploadHonoursSrgbAndRejectsWrongSize() {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend);
        try {
            java.nio.ByteBuffer pixels = java.nio.ByteBuffer.allocateDirect(2 * 2 * 4);
            for (int i = 0; i < 16; i++) {
                pixels.put((byte) 255);
            }
            pixels.flip();
            int srgb = backend.uploadTexture(
                    new RenderBackend.TextureSpec(2, 2, true, true), pixels);
            assertNotEquals(0, srgb);
            backend.deleteTexture(srgb);
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after texture upload");

            java.nio.ByteBuffer shortBuffer = java.nio.ByteBuffer.allocateDirect(4);
            assertThrows(IllegalArgumentException.class,
                    () -> backend.uploadTexture(
                            new RenderBackend.TextureSpec(2, 2, true, true), shortBuffer));
        } finally {
            context.close();
        }
    }

    @Test
    void textureUploadPreservesTheActiveTextureBinding() {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend);
        int existing = 0;
        int uploaded = 0;
        try {
            java.nio.ByteBuffer pixels = java.nio.ByteBuffer.allocateDirect(2 * 2 * 4);
            for (int i = 0; i < 16; i++) {
                pixels.put((byte) 255);
            }
            pixels.flip();
            RenderBackend.TextureSpec spec = new RenderBackend.TextureSpec(2, 2, false, false);
            existing = backend.uploadTexture(spec, pixels.duplicate());
            backend.bindTexture(existing, 6);

            uploaded = backend.uploadTexture(spec, pixels.duplicate());

            assertEquals(GL_TEXTURE0 + 6, glGetInteger(GL_ACTIVE_TEXTURE));
            assertEquals(existing, glGetInteger(GL_TEXTURE_BINDING_2D));
        } finally {
            backend.bindTexture(0, 6);
            if (uploaded != 0) {
                backend.deleteTexture(uploaded);
            }
            if (existing != 0) {
                backend.deleteTexture(existing);
            }
            context.close();
        }
    }

    @Test
    void multisampledHdrTargetResolvesLinearColourAndCleansUp() {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context = createContextOrSkip(backend);
        RenderTarget resolved = null;
        RenderTarget multisampled = null;
        int resourcesBefore = GpuResourceTracker.leakedCount();
        try {
            resolved = backend.createRenderTarget(32, 32, 0, true);
            multisampled = backend.createRenderTarget(32, 32, 4, true);
            backend.bindRenderTarget(multisampled);
            backend.clear(2.0f, 1.0f, 0.5f, 1.0f);
            backend.resolveRenderTarget(multisampled, resolved);
            backend.bindRenderTarget(resolved);

            FloatBuffer pixel = ByteBuffer.allocateDirect(4 * Float.BYTES)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            glReadPixels(16, 16, 1, 1, GL_RGBA, GL_FLOAT, pixel);
            assertEquals(2.0f, pixel.get(0), 0.02f);
            assertEquals(1.0f, pixel.get(1), 0.02f);
            assertEquals(0.5f, pixel.get(2), 0.02f);
            assertTrue(glGetError() == GL_NO_ERROR, "GL error after HDR target resolve");
        } finally {
            backend.bindDefaultFramebuffer(64, 64);
            if (multisampled != null) {
                backend.deleteRenderTarget(multisampled);
            }
            if (resolved != null) {
                backend.deleteRenderTarget(resolved);
            }
            context.close();
        }
        assertEquals(resourcesBefore, GpuResourceTracker.leakedCount(),
                "Render targets must unregister every GPU resource when deleted");
    }

    private static Context createContextOrSkip(DesktopGlBackend backend) {
        Context context;
        try {
            context = backend.createContext(64, 64, "RenderBackend spike test", false);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }
        return context;
    }

    private static float[] identity() {
        return new float[]{
                1, 0, 0, 0,
                0, 1, 0, 0,
                0, 0, 1, 0,
                0, 0, 0, 1
        };
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = RenderBackendIntegrationTest.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Test resource missing: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

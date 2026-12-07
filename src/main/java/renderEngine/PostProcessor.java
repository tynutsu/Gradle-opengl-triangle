package renderEngine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import core.render.RenderBackend;
import core.render.RenderBackend.RenderTarget;

/**
 * Owns the scene's linear HDR targets and the final tone-mapping
 * pass. GPU resources are created lazily on the render thread.
 */
final class PostProcessor {

    private final RenderBackend backend;
    private RenderTarget sceneTarget;
    private RenderTarget resolvedTarget;
    private int width;
    private int height;
    private int samples = -1;
    private int program = -1;
    private int fullscreenQuad = -1;

    PostProcessor(RenderBackend backend) {
        this.backend = backend;
    }

    void beginScene(int width, int height, int requestedSamples) {
        ensureTargets(width, height, requestedSamples);
        backend.bindRenderTarget(sceneTarget);
    }

    /**
     * Presents the scene target to the window. The target may
     * be smaller than the window (Chapter 07 §7.2 render
     * scale): the fullscreen quad upscales it to
     * {@code windowWidth} × {@code windowHeight}.
     */
    void finishScene(PostProcessingSettings settings, int windowWidth, int windowHeight) {
        ensureProgram();
        RenderTarget source = sceneTarget;
        if (sceneTarget.multisampled()) {
            backend.resolveRenderTarget(sceneTarget, resolvedTarget);
            source = resolvedTarget;
        }

        backend.bindDefaultFramebuffer(windowWidth, windowHeight);
        backend.setFramebufferSrgb(true);
        backend.setDepthTest(false);
        backend.setDepthMask(false);
        backend.setBlending(false);
        backend.setCullFace(false);
        backend.useProgram(program);
        backend.bindTexture(source.colorTexture(), 0);
        backend.setInt(program, "uSceneTexture", 0);
        backend.setVec3(program, "uTexelSize", 1.0f / width, 1.0f / height, 0.0f);
        backend.setFloat(program, "uExposure", settings.exposure());
        backend.setInt(program, "uBloomEnabled", settings.bloom() ? 1 : 0);
        backend.setInt(program, "uVignetteEnabled", settings.vignette() ? 1 : 0);
        backend.setInt(program, "uFxaaEnabled", settings.fxaa() ? 1 : 0);
        backend.drawMesh(fullscreenQuad);
        backend.setDepthMask(true);
        backend.setDepthTest(true);
        backend.setCullFace(true);
    }

    void clear() {
        if (fullscreenQuad >= 0) {
            backend.deleteMesh(fullscreenQuad);
            fullscreenQuad = -1;
        }
        if (program >= 0) {
            backend.deleteProgram(program);
            program = -1;
        }
        if (resolvedTarget != null) {
            backend.deleteRenderTarget(resolvedTarget);
            resolvedTarget = null;
        }
        if (sceneTarget != null) {
            backend.deleteRenderTarget(sceneTarget);
            sceneTarget = null;
        }
        width = 0;
        height = 0;
        samples = -1;
    }

    private void ensureTargets(int targetWidth, int targetHeight, int targetSamples) {
        if (targetWidth <= 0 || targetHeight <= 0) {
            throw new IllegalArgumentException("Render target dimensions must be positive");
        }
        if (sceneTarget != null && width == targetWidth && height == targetHeight
                && samples == targetSamples) {
            return;
        }

        RenderTarget nextScene = backend.createRenderTarget(
                targetWidth, targetHeight, targetSamples, true);
        RenderTarget nextResolved = null;
        try {
            if (targetSamples > 0) {
                nextResolved = backend.createRenderTarget(targetWidth, targetHeight, 0, false);
            }
        } catch (RuntimeException | Error failure) {
            backend.deleteRenderTarget(nextScene);
            throw failure;
        }

        if (resolvedTarget != null) {
            backend.deleteRenderTarget(resolvedTarget);
        }
        if (sceneTarget != null) {
            backend.deleteRenderTarget(sceneTarget);
        }
        sceneTarget = nextScene;
        resolvedTarget = nextResolved;
        width = targetWidth;
        height = targetHeight;
        samples = targetSamples;
    }

    private void ensureProgram() {
        if (program >= 0) {
            return;
        }
        int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, loadShader("post.vert"));
        int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, loadShader("post.frag"));
        program = backend.linkProgram(vertex, fragment, Map.of(
                "aPosition", constants.AttributeList.POSITIONS,
                "aUv", constants.AttributeList.UVS));
        float[] positions = {
                -1, -1, 0, 1, -1, 0, 1, 1, 0,
                -1, -1, 0, 1, 1, 0, -1, 1, 0
        };
        float[] uvs = {
                0, 0, 1, 0, 1, 1,
                0, 0, 1, 1, 0, 1
        };
        fullscreenQuad = backend.createMesh(new RenderBackend.MeshData(positions, null, uvs, null));
    }

    private String loadShader(String name) {
        try (var input = getClass().getResourceAsStream("/shaders/" + name)) {
            if (input == null) {
                throw new IllegalStateException("Shader not found on the classpath: /shaders/" + name);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read shader " + name + ": " + e.getMessage(), e);
        }
    }
}

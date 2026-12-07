package renderEngine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import core.render.RenderBackend;
import scene.CameraSystem;
import scene.Entity;
import scene.Mat4;
import scene.Scene;
import scene.TextRenderer;
import scene.Transform;
import scene.Vec3;

/** Renders unlit scene text from the bundled signed-distance font atlas. */
final class SceneTextRenderer {

    private static final Logger LOG = LoggerFactory.getLogger(SceneTextRenderer.class);
    private static final int MAX_CACHED_MESHES = 256;

    private final RenderBackend backend;
    private final Set<Integer> warnedMissingGlyphs = new HashSet<>();
    private final LinkedHashMap<MeshKey, Integer> meshes = new LinkedHashMap<>(16, 0.75f, true);
    private SdfFontAtlas atlas;
    private int atlasTexture = -1;
    private int program = -1;

    SceneTextRenderer(RenderBackend backend) {
        this.backend = backend;
    }

    void preload(Scene scene) {
        for (Entity entity : scene.entitiesWith(TextRenderer.class, Transform.class)) {
            TextRenderer text = scene.getComponent(entity, TextRenderer.class);
            if (text.visible() && !text.text().isBlank()) {
                meshFor(text);
            }
        }
    }

    void render(Scene scene, CameraSystem.ResolvedCamera camera) {
        List<TextDraw> draws = new ArrayList<>();
        Vec3 cameraPosition = PbrRenderer.positionFromViewMatrix(camera.view());
        for (Entity entity : scene.entitiesWith(TextRenderer.class, Transform.class)) {
            TextRenderer text = scene.getComponent(entity, TextRenderer.class);
            if (!text.visible() || text.text().isBlank()) {
                continue;
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            Vec3 delta = transform.worldPosition().subtract(cameraPosition);
            int mesh = meshFor(text);
            if (mesh >= 0) {
                draws.add(new TextDraw(transform, text, mesh, delta.dot(delta)));
            }
        }
        if (draws.isEmpty()) {
            return;
        }
        draws.sort(Comparator.comparingInt((TextDraw draw) -> draw.text().layer())
                .thenComparing(Comparator.comparingDouble(TextDraw::distanceSquared).reversed()));
        ensureProgram();

        backend.setDepthTest(true);
        backend.setDepthMask(false);
        backend.setBlending(true);
        backend.setCullFace(false);
        try {
            backend.useProgram(program);
            backend.setMat4(program, "uView", camera.view().toArray());
            backend.setMat4(program, "uProjection", camera.projection().toArray());
            // World-space text renders near the atlas's baked size,
            // so the smoothing scale stays 1 — the scale is a UI
            // concern (UiRenderer sets sizePx / 42 for small text).
            backend.setFloat(program, "uSmoothScale", 1.0f);
            backend.setInt(program, "uFontAtlas", 0);
            backend.bindTexture(atlasTexture, 0);
            for (TextDraw draw : draws) {
                Mat4 model = draw.text().billboard()
                        ? Mat4.billboard(draw.transform().worldPosition(), camera.view(),
                                SceneSpriteRenderer.worldScale(draw.transform().worldMatrix()))
                        : draw.transform().worldMatrix();
                backend.setMat4(program, "uModel", model.toArray());
                Vec3 colour = draw.text().colour();
                backend.setVec3(program, "uColour", colour.x(), colour.y(), colour.z());
                backend.drawMesh(draw.mesh());
            }
        } finally {
            backend.setBlending(false);
            backend.setDepthMask(true);
            backend.setCullFace(true);
        }
    }

    void clear() {
        for (int mesh : meshes.values()) {
            backend.deleteMesh(mesh);
        }
        meshes.clear();
        if (atlasTexture >= 0) {
            backend.deleteTexture(atlasTexture);
            atlasTexture = -1;
        }
        if (program >= 0) {
            backend.deleteProgram(program);
            program = -1;
        }
        atlas = null;
        warnedMissingGlyphs.clear();
    }

    private int meshFor(TextRenderer text) {
        ensureAtlas();
        MeshKey key = new MeshKey(text.text(), Float.floatToIntBits(text.worldHeight()));
        Integer cached = meshes.get(key);
        if (cached != null) {
            return cached;
        }
        RenderBackend.MeshData meshData = atlas.meshData(text.text(), text.worldHeight(), codePoint -> {
            if (warnedMissingGlyphs.add(codePoint)) {
                LOG.warn("Font atlas is missing glyph U+{}; rendering a replacement square",
                        Integer.toHexString(codePoint).toUpperCase(java.util.Locale.ROOT));
            }
        });
        if (meshData == null) {
            return -1;
        }
        int handle = backend.createMesh(meshData);
        meshes.put(key, handle);
        if (meshes.size() > MAX_CACHED_MESHES) {
            Iterator<Map.Entry<MeshKey, Integer>> iterator = meshes.entrySet().iterator();
            Map.Entry<MeshKey, Integer> oldest = iterator.next();
            backend.deleteMesh(oldest.getValue());
            iterator.remove();
        }
        return handle;
    }

    private void ensureAtlas() {
        if (atlas != null) {
            return;
        }
        SdfFontAtlas loaded = SdfFontAtlas.loadBundled();
        int texture = backend.uploadTexture(
                new RenderBackend.TextureSpec(loaded.width(), loaded.height(), false, false), loaded.pixels());
        atlas = loaded;
        atlasTexture = texture;
    }

    private void ensureProgram() {
        if (program >= 0) {
            return;
        }
        int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, loadShader("text.vert"));
        int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, loadShader("text.frag"));
        program = backend.linkProgram(vertex, fragment, Map.of(
                "aPosition", constants.AttributeList.POSITIONS,
                "aUv", constants.AttributeList.UVS));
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

    private record MeshKey(String text, int worldHeightBits) {
    }

    private record TextDraw(Transform transform, TextRenderer text, int mesh, float distanceSquared) {
    }
}

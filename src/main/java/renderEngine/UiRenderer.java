package renderEngine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import core.render.RenderBackend;
import scene.Mat4;
import ui.minimal.UiDrawList;

/**
 * Turns a {@link UiDrawList} into pixels (Chapter 04 §4.2):
 * batched quads for rects, the Chapter 03 SDF font atlas for
 * text. This is the only place that knows how ui-minimal draws;
 * the toolkit itself is pure logic.
 *
 * <p>Coordinates: UI space is pixels, y-down from the top-left.
 * The projection is an orthographic box over the whole window,
 * y-up in the shader's space, so every model matrix translates
 * by {@code height - y} — there is no y-flip in the geometry,
 * the flip is in the translation, and text baselines land where
 * the draw list says the top of the text is.
 *
 * <p>UI colours are specified in sRGB and drawn with
 * {@code GL_FRAMEBUFFER_SRGB} off, so they come out as written
 * — the scene pass leaves sRGB on, and the next frame's scene
 * pass turns it back on, so nothing else is affected.
 */
public final class UiRenderer {

    private static final Logger LOG = LoggerFactory.getLogger(UiRenderer.class);
    private static final int MAX_CACHED_TEXT_MESHES = 128;

    private final RenderBackend backend;
    private final Set<Integer> warnedMissingGlyphs = new HashSet<>();
    private final Map<TextKey, Integer> textMeshes = new LinkedHashMap<>(16, 0.75f, true);
    private SdfFontAtlas atlas;
    private int atlasTexture = -1;
    private int rectProgram = -1;
    private int textProgram = -1;
    private int quad = -1;

    public UiRenderer(RenderBackend backend) {
        this.backend = backend;
    }

    /**
     * Draws the whole list over whatever is already in the
     * framebuffer (the scene, in the editor). A no-op for an
     * empty list or a degenerate size.
     */
    public void render(UiDrawList drawList, int width, int height) {
        if (drawList == null || drawList.isEmpty() || width <= 0 || height <= 0) {
            return;
        }
        ensurePrograms();
        Mat4 projection = Mat4.orthographicBounds(0, width, 0, height, 0, 1);
        backend.setFramebufferSrgb(false);
        backend.setDepthTest(false);
        backend.setDepthMask(false);
        backend.setBlending(true);
        backend.setCullFace(false);

        backend.useProgram(rectProgram);
        backend.setMat4(rectProgram, "uView", Mat4.IDENTITY.toArray());
        backend.setMat4(rectProgram, "uProjection", projection.toArray());
        for (UiDrawList.Command command : drawList.commands()) {
            if (command instanceof UiDrawList.Rect rect) {
                float[] colour = argbToFloats(rect.argb());
                // The backend has no vec4 uniform setter, so the
                // colour is a vec3 and the alpha a separate float.
                backend.setVec3(rectProgram, "uColour", colour[0], colour[1], colour[2]);
                backend.setFloat(rectProgram, "uAlpha", colour[3]);
                Mat4 model = Mat4.translation(
                        new scene.Vec3(rect.x(), height - rect.y() - rect.height(), 0))
                        .multiply(Mat4.scale(new scene.Vec3(rect.width(), rect.height(), 1)));
                backend.setMat4(rectProgram, "uModel", model.toArray());
                backend.drawMesh(quad);
            } else if (command instanceof UiDrawList.Line line) {
                // A line is the same unit quad, rotated so its
                // local x-axis runs along the line and centred on
                // it: the shader's y is up, the UI's y is down,
                // so the angle flips sign.
                float dx = line.x2() - line.x1();
                float dy = line.y2() - line.y1();
                float length = (float) Math.sqrt(dx * dx + dy * dy);
                if (length <= 0 || line.thickness() <= 0) {
                    continue;
                }
                float angle = (float) Math.toDegrees(Math.atan2(-dy, dx));
                float[] colour = argbToFloats(line.argb());
                backend.setVec3(rectProgram, "uColour", colour[0], colour[1], colour[2]);
                backend.setFloat(rectProgram, "uAlpha", colour[3]);
                Mat4 model = Mat4.translation(
                                new scene.Vec3(line.x1(), height - line.y1(), 0))
                        .multiply(Mat4.rotationYXZ(new scene.Vec3(0, 0, angle)))
                        .multiply(Mat4.translation(
                                new scene.Vec3(0, -line.thickness() / 2, 0)))
                        .multiply(Mat4.scale(
                                new scene.Vec3(length, line.thickness(), 1)));
                backend.setMat4(rectProgram, "uModel", model.toArray());
                backend.drawMesh(quad);
            }
        }

        ensureAtlas();
        backend.useProgram(textProgram);
        backend.setMat4(textProgram, "uView", Mat4.IDENTITY.toArray());
        backend.setMat4(textProgram, "uProjection", projection.toArray());
        backend.setInt(textProgram, "uFontAtlas", 0);
        backend.bindTexture(atlasTexture, 0);
        for (UiDrawList.Command command : drawList.commands()) {
            if (command instanceof UiDrawList.Text text) {
                if (text.text().isBlank()) {
                    continue;
                }
                int mesh = meshFor(text.text(), text.sizePx());
                if (mesh < 0) {
                    continue;
                }
                float[] colour = argbToFloats(text.argb());
                backend.setVec3(textProgram, "uColour", colour[0], colour[1], colour[2]);
                float baselineY = text.y() + text.sizePx() * atlas.ascent() / atlas.lineHeight();
                Mat4 model = Mat4.translation(
                        new scene.Vec3(text.x(), height - baselineY, 0));
                backend.setMat4(textProgram, "uModel", model.toArray());
                backend.drawMesh(mesh);
            }
        }

        backend.setBlending(false);
        backend.setDepthMask(true);
        backend.setDepthTest(true);
        backend.setCullFace(true);
    }

    /** Releases every GPU resource this renderer owns. */
    public void clear() {
        for (int mesh : textMeshes.values()) {
            backend.deleteMesh(mesh);
        }
        textMeshes.clear();
        if (quad >= 0) {
            backend.deleteMesh(quad);
            quad = -1;
        }
        if (rectProgram >= 0) {
            backend.deleteProgram(rectProgram);
            rectProgram = -1;
        }
        if (textProgram >= 0) {
            backend.deleteProgram(textProgram);
            textProgram = -1;
        }
        if (atlasTexture >= 0) {
            backend.deleteTexture(atlasTexture);
            atlasTexture = -1;
        }
        atlas = null;
    }

    private int meshFor(String text, float sizePx) {
        TextKey key = new TextKey(text, Float.floatToIntBits(sizePx));
        Integer cached = textMeshes.get(key);
        if (cached != null) {
            return cached;
        }
        RenderBackend.MeshData meshData = atlas.meshData(text, sizePx, codePoint -> {
            if (warnedMissingGlyphs.add(codePoint)) {
                LOG.warn("Font atlas is missing glyph U+{}; rendering a replacement square",
                        Integer.toHexString(codePoint).toUpperCase(java.util.Locale.ROOT));
            }
        });
        if (meshData == null) {
            return -1;
        }
        int handle = backend.createMesh(meshData);
        textMeshes.put(key, handle);
        if (textMeshes.size() > MAX_CACHED_TEXT_MESHES) {
            Iterator<Map.Entry<TextKey, Integer>> iterator = textMeshes.entrySet().iterator();
            Map.Entry<TextKey, Integer> oldest = iterator.next();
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
                new RenderBackend.TextureSpec(loaded.width(), loaded.height(), false, false),
                loaded.pixels());
        atlas = loaded;
        atlasTexture = texture;
    }

    private void ensurePrograms() {
        if (rectProgram < 0) {
            int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, loadShader("ui.vert"));
            int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, loadShader("ui.frag"));
            rectProgram = backend.linkProgram(vertex, fragment, Map.of(
                    "aPosition", constants.AttributeList.POSITIONS,
                    "aUv", constants.AttributeList.UVS));
            float[] positions = {
                    0, 0, 0, 1, 0, 0, 1, 1, 0,
                    0, 0, 0, 1, 1, 0, 0, 1, 0
            };
            float[] uvs = {
                    0, 0, 1, 0, 1, 1,
                    0, 0, 1, 1, 0, 1
            };
            quad = backend.createMesh(new RenderBackend.MeshData(positions, null, uvs, null));
        }
        if (textProgram < 0) {
            int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, loadShader("text.vert"));
            int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, loadShader("text.frag"));
            textProgram = backend.linkProgram(vertex, fragment, Map.of(
                    "aPosition", constants.AttributeList.POSITIONS,
                    "aUv", constants.AttributeList.UVS));
        }
    }

    /** ARGB int to [r, g, b, a] floats in 0..1. */
    static float[] argbToFloats(int argb) {
        return new float[]{
                ((argb >> 16) & 0xFF) / 255.0f,
                ((argb >> 8) & 0xFF) / 255.0f,
                (argb & 0xFF) / 255.0f,
                ((argb >> 24) & 0xFF) / 255.0f
        };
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

    private record TextKey(String text, int sizeBits) {
    }
}

package renderEngine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import core.render.RenderBackend;
import scene.CameraSystem;
import scene.Entity;
import scene.Mat4;
import scene.Scene;
import scene.SpriteRenderer;
import scene.Transform;
import scene.Vec3;

/** Draws unlit, alpha-blended scene sprites after opaque geometry. */
final class SceneSpriteRenderer {

    private final RenderBackend backend;
    private final PbrRenderer owner;
    private int program = -1;
    private int quad = -1;

    SceneSpriteRenderer(RenderBackend backend, PbrRenderer owner) {
        this.backend = backend;
        this.owner = owner;
    }

    void render(Scene scene, CameraSystem.ResolvedCamera camera) {
        List<SpriteDraw> draws = new ArrayList<>();
        Vec3 cameraPosition = PbrRenderer.positionFromViewMatrix(camera.view());
        for (Entity entity : scene.entitiesWith(SpriteRenderer.class, Transform.class)) {
            SpriteRenderer sprite = scene.getComponent(entity, SpriteRenderer.class);
            if (!sprite.visible()) {
                continue;
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            Vec3 position = transform.worldPosition();
            Vec3 delta = position.subtract(cameraPosition);
            float distanceSquared = delta.dot(delta);
            PbrRenderer.TextureResource texture =
                    owner.textureResourceForAsset(sprite.textureAssetId(), scene.nameOf(entity));
            draws.add(new SpriteDraw(transform, sprite, texture, distanceSquared));
        }
        if (draws.isEmpty()) {
            return;
        }
        draws.sort(Comparator.comparingInt((SpriteDraw draw) -> draw.sprite().layer())
                .thenComparing(Comparator.comparingDouble(SpriteDraw::distanceSquared).reversed()));
        ensureProgram();

        backend.setDepthTest(true);
        backend.setDepthMask(false);
        backend.setBlending(true);
        backend.setCullFace(false);
        backend.useProgram(program);
        backend.setMat4(program, "uView", camera.view().toArray());
        backend.setMat4(program, "uProjection", camera.projection().toArray());
        backend.setInt(program, "uTexture", 0);
        for (SpriteDraw draw : draws) {
            SpriteRenderer sprite = draw.sprite();
            float width = (float) draw.texture().width() / sprite.pixelsPerUnit();
            float height = (float) draw.texture().height() / sprite.pixelsPerUnit();
            Mat4 model;
            if (sprite.billboard()) {
                Vec3 worldScale = worldScale(draw.transform().worldMatrix());
                model = Mat4.billboard(draw.transform().worldPosition(), camera.view(),
                        new Vec3(worldScale.x() * width, worldScale.y() * height, worldScale.z()));
            } else {
                model = draw.transform().worldMatrix().multiply(Mat4.scale(new Vec3(width, height, 1)));
            }
            backend.setMat4(program, "uModel", model.toArray());
            backend.bindTexture(draw.texture().handle(), 0);
            backend.drawMesh(quad);
        }
        backend.setBlending(false);
        backend.setDepthMask(true);
        backend.setCullFace(true);
    }

    void clear() {
        if (quad >= 0) {
            backend.deleteMesh(quad);
            quad = -1;
        }
        if (program >= 0) {
            backend.deleteProgram(program);
            program = -1;
        }
    }

    private void ensureProgram() {
        if (program >= 0) {
            return;
        }
        int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, loadShader("sprite.vert"));
        int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, loadShader("sprite.frag"));
        program = backend.linkProgram(vertex, fragment, Map.of(
                "aPosition", constants.AttributeList.POSITIONS,
                "aUv", constants.AttributeList.UVS));
        float[] positions = {
                -0.5f, -0.5f, 0, 0.5f, -0.5f, 0, 0.5f, 0.5f, 0,
                -0.5f, -0.5f, 0, 0.5f, 0.5f, 0, -0.5f, 0.5f, 0
        };
        float[] uvs = {
                0, 0, 1, 0, 1, 1,
                0, 0, 1, 1, 0, 1
        };
        quad = backend.createMesh(new RenderBackend.MeshData(positions, null, uvs, null));
    }

    static Vec3 worldScale(Mat4 matrix) {
        float[] m = matrix.toArray();
        return new Vec3(
                length(m[0], m[1], m[2]),
                length(m[4], m[5], m[6]),
                length(m[8], m[9], m[10]));
    }

    private static float length(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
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

    private record SpriteDraw(Transform transform, SpriteRenderer sprite,
                              PbrRenderer.TextureResource texture, float distanceSquared) {
    }
}

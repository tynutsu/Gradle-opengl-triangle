package renderEngine;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import core.render.RenderBackend;
import core.render.RenderBackend.ShadowMap;
import scene.Camera;
import scene.CameraSystem;
import scene.Entity;
import scene.Fog;
import scene.IrradianceProbe;
import scene.Light;
import scene.LightBudget;
import scene.Mat4;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

/** Owns scene-light uniforms, shadow maps, the procedural sky and diffuse IBL texture. */
final class SceneLighting {

    private static final Logger LOG = LoggerFactory.getLogger(SceneLighting.class);
    /** The game's light-blue sky. The editor overrides both with a darker pair (below). */
    static final Vec3 SKY_ZENITH = new Vec3(0.38f, 0.61f, 0.84f);
    static final Vec3 SKY_HORIZON = new Vec3(0.69f, 0.79f, 0.83f);

    private Vec3 skyZenith = SKY_ZENITH;
    private Vec3 skyHorizon = SKY_HORIZON;

    /**
     * Overrides the procedural sky's colours — the editor's
     * darker background (2026-12-07 editor UI review, finding
     * 7). The game never calls this and keeps the light sky.
     */
    void setSkyColours(Vec3 zenith, Vec3 horizon) {
        this.skyZenith = zenith;
        this.skyHorizon = horizon;
    }

    private static final int SHADOW_TEXTURE_UNIT_BASE = 1;
    private static final int IRRADIANCE_TEXTURE_UNIT = 6;

    record FrameLight(Light light, Vec3 position, Vec3 direction,
                      int shadowMapIndex, Mat4 shadowMatrix, ShadowMap shadowMap) {
    }

    private final RenderBackend backend;
    private final Map<Long, ShadowMap> shadowMaps = new HashMap<>();
    private final Set<Long> warnedUnbakedProbes = new HashSet<>();
    private int skyProgram = -1;
    private int shadowProgram = -1;
    private int skyMesh = -1;
    private int irradianceMapHandle = -1;

    /** Video settings (Chapter 07 §7.3): false renders no shadow maps at all (LOW preset). */
    private boolean shadowsEnabled = true;

    /**
     * Video settings (Chapter 07 §7.3): the shadow map size
     * cap in pixels — a light's map is never larger than
     * this. Zero means no cap. Lights that ask for less keep
     * their own size; the cap only ever shrinks.
     */
    private int shadowMapSizeCap;

    SceneLighting(RenderBackend backend) {
        this.backend = backend;
    }

    /** Whether shadow maps render at all (Chapter 07 §7.3). */
    public void setShadowsEnabled(boolean enabled) {
        shadowsEnabled = enabled;
    }

    /** The shadow map size cap in pixels (0 = no cap; Chapter 07 §7.3). */
    public void setShadowMapSizeCap(int cap) {
        shadowMapSizeCap = Math.max(0, cap);
    }

    List<FrameLight> prepare(Scene scene, CameraSystem.ResolvedCamera camera,
                             float aspect, List<PbrRenderer.DrawItem> shadowCasters) {
        ensureInitialized();
        List<LightBudget.Entry> budgetEntries = new ArrayList<>();
        for (Entity entity : scene.entitiesWith(Light.class)) {
            budgetEntries.add(new LightBudget.Entry(scene.nameOf(entity), entity.id,
                    scene.getComponent(entity, Light.class)));
        }
        LightBudget.validate(budgetEntries);

        List<FrameLight> lights = new ArrayList<>(budgetEntries.size());
        Set<Long> liveShadowIds = new HashSet<>();
        int nextShadowMap = 0;
        for (Entity entity : scene.entitiesWith(Light.class)) {
            Light light = scene.getComponent(entity, Light.class);
            Transform transform = scene.getComponent(entity, Transform.class);
            Mat4 world = transform == null ? Mat4.IDENTITY : transform.worldMatrix();
            Vec3 position = world.transformPoint(Vec3.ZERO);
            Vec3 direction = world.transformDirection(new Vec3(0, 0, -1)).normalised();
            if (direction.dot(direction) < 1e-8f) {
                direction = light.type() == Light.Type.DIRECTIONAL
                        ? new Vec3(0, -1, 0) : new Vec3(0, 0, -1);
            }

            int shadowIndex = -1;
            ShadowMap shadowMap = null;
            Mat4 shadowMatrix = Mat4.IDENTITY;
            if (light.castShadow() && shadowsEnabled) {
                liveShadowIds.add(entity.id);
                int effectiveSize = shadowMapSizeCap > 0
                        ? Math.min(light.shadowMapSize(), shadowMapSizeCap)
                        : light.shadowMapSize();
                shadowMap = shadowMapFor(entity.id, effectiveSize);
                shadowIndex = nextShadowMap++;
                shadowMatrix = light.type() == Light.Type.DIRECTIONAL
                        ? ShadowCamera.directional(camera, aspect, direction, effectiveSize)
                        : ShadowCamera.spot(position, direction, light.outerConeDegrees(), light.range());
            }
            lights.add(new FrameLight(light, position, direction,
                    shadowIndex, shadowMatrix, shadowMap));
        }
        for (Map.Entry<Long, ShadowMap> entry : new ArrayList<>(shadowMaps.entrySet())) {
            if (!liveShadowIds.contains(entry.getKey())) {
                backend.deleteShadowMap(entry.getValue());
                shadowMaps.remove(entry.getKey());
            }
        }
        renderShadowMaps(shadowCasters, lights);
        return lights;
    }

    void renderSky(CameraSystem.ResolvedCamera camera, float aspect, List<FrameLight> lights) {
        Vec3 sunDirection = new Vec3(0, -1, 0);
        Vec3 sunColour = Vec3.ONE;
        boolean hasSun = false;
        for (FrameLight light : lights) {
            if (light.light().type() == Light.Type.DIRECTIONAL) {
                sunDirection = light.direction();
                sunColour = light.light().colour().multiply(light.light().intensity());
                hasSun = true;
                break;
            }
        }
        float[] view = camera.view().toArray();
        Vec3 right = new Vec3(view[0], view[4], view[8]).normalised();
        Vec3 up = new Vec3(view[1], view[5], view[9]).normalised();
        Vec3 forward = new Vec3(-view[2], -view[6], -view[10]).normalised();
        float tanHalfFov = camera.camera().projection() == Camera.Projection.PERSPECTIVE
                ? (float) Math.tan(Math.toRadians(camera.camera().fovDegrees()) * 0.5f)
                : 1.0f;
        backend.useProgram(skyProgram);
        backend.setVec3(skyProgram, "uSkyZenith",
                skyZenith.x(), skyZenith.y(), skyZenith.z());
        backend.setVec3(skyProgram, "uSkyHorizon",
                skyHorizon.x(), skyHorizon.y(), skyHorizon.z());
        backend.setVec3(skyProgram, "uSunDirection",
                sunDirection.x(), sunDirection.y(), sunDirection.z());
        backend.setVec3(skyProgram, "uSunColour", sunColour.x(), sunColour.y(), sunColour.z());
        backend.setInt(skyProgram, "uSunEnabled", hasSun ? 1 : 0);
        backend.setVec3(skyProgram, "uCameraForward", forward.x(), forward.y(), forward.z());
        backend.setVec3(skyProgram, "uCameraRight", right.x(), right.y(), right.z());
        backend.setVec3(skyProgram, "uCameraUp", up.x(), up.y(), up.z());
        backend.setFloat(skyProgram, "uAspect", aspect);
        backend.setFloat(skyProgram, "uTanHalfFov", tanHalfFov);
        backend.drawMesh(skyMesh);
    }

    void uploadUniforms(int program, Fog fog, List<FrameLight> lights, Scene scene) {
        uploadLights(program, lights);
        uploadFog(program, fog);
        uploadProbes(program, scene);
        backend.bindTexture(irradianceMapHandle, IRRADIANCE_TEXTURE_UNIT);
        backend.setInt(program, "uIrradianceMap", IRRADIANCE_TEXTURE_UNIT);
    }

    private void uploadProbes(int program, Scene scene) {
        List<Entity> probes = new ArrayList<>();
        for (Entity entity : scene.entitiesWith(IrradianceProbe.class, Transform.class)) {
            IrradianceProbe probe = scene.getComponent(entity, IrradianceProbe.class);
            if (!probe.isBaked()) {
                if (warnedUnbakedProbes.add(entity.id)) {
                    LOG.warn("Irradiance probe '{}' has not been baked; using global irradiance there",
                            scene.nameOf(entity));
                }
                continue;
            }
            probes.add(entity);
        }
        if (probes.size() > IrradianceProbe.MAX_PROBES) {
            throw new IllegalArgumentException("Scene has " + probes.size()
                    + " baked irradiance probes; maximum is " + IrradianceProbe.MAX_PROBES);
        }
        backend.setInt(program, "uProbeCount", probes.size());
        for (int i = 0; i < probes.size(); i++) {
            Entity entity = probes.get(i);
            IrradianceProbe probe = scene.getComponent(entity, IrradianceProbe.class);
            Vec3 position = scene.getComponent(entity, Transform.class).worldPosition();
            backend.setVec3(program, "uProbePositions[" + i + "]",
                    position.x(), position.y(), position.z());
            backend.setFloat(program, "uProbeRadii[" + i + "]", probe.influenceRadius());
            float[] coefficients = probe.coefficients();
            for (int coefficient = 0; coefficient < IrradianceProbe.SH_COEFFICIENT_COUNT; coefficient++) {
                int offset = coefficient * IrradianceProbe.CHANNEL_COUNT;
                int uniformIndex = i * IrradianceProbe.SH_COEFFICIENT_COUNT + coefficient;
                backend.setVec3(program, "uProbeCoefficients[" + uniformIndex + "]",
                        coefficients[offset], coefficients[offset + 1], coefficients[offset + 2]);
            }
        }
    }

    private void uploadLights(int program, List<FrameLight> lights) {
        backend.setInt(program, "uLightCount", lights.size());
        ShadowMap[] shadowMapsByIndex = new ShadowMap[
                Light.MAX_SHADOWED_DIRECTIONAL_LIGHTS + Light.MAX_SHADOWED_SPOT_LIGHTS];
        for (FrameLight light : lights) {
            if (light.shadowMapIndex() >= 0) {
                shadowMapsByIndex[light.shadowMapIndex()] = light.shadowMap();
            }
        }
        for (int i = 0; i < shadowMapsByIndex.length; i++) {
            ShadowMap shadowMap = shadowMapsByIndex[i];
            if (shadowMap == null) {
                continue;
            }
            int unit = SHADOW_TEXTURE_UNIT_BASE + i;
            backend.bindTexture(shadowMap.texture(), unit);
            backend.setInt(program, "uShadowMaps[" + i + "]", unit);
            backend.setFloat(program, "uShadowTexelSizes[" + i + "]", 1.0f / shadowMap.size());
        }
        for (int i = 0; i < lights.size(); i++) {
            FrameLight frameLight = lights.get(i);
            Light light = frameLight.light();
            String prefix = "uLights[" + i + "].";
            backend.setInt(program, prefix + "type", switch (light.type()) {
                case DIRECTIONAL -> 0;
                case POINT -> 1;
                case SPOT -> 2;
            });
            backend.setVec3(program, prefix + "position",
                    frameLight.position().x(), frameLight.position().y(), frameLight.position().z());
            backend.setVec3(program, prefix + "direction",
                    frameLight.direction().x(), frameLight.direction().y(), frameLight.direction().z());
            backend.setVec3(program, prefix + "colour",
                    light.colour().x(), light.colour().y(), light.colour().z());
            backend.setFloat(program, prefix + "intensity", light.intensity());
            backend.setFloat(program, prefix + "range", light.range());
            backend.setFloat(program, prefix + "innerConeCos",
                    (float) Math.cos(Math.toRadians(light.innerConeDegrees())));
            backend.setFloat(program, prefix + "outerConeCos",
                    (float) Math.cos(Math.toRadians(light.outerConeDegrees())));
            backend.setInt(program, prefix + "shadowMapIndex", frameLight.shadowMapIndex());
            backend.setMat4(program, prefix + "shadowMatrix", frameLight.shadowMatrix().toArray());
        }
    }

    private void uploadFog(int program, Fog fog) {
        backend.setInt(program, "uFogEnabled", fog == null ? 0 : 1);
        Vec3 colour = fog == null ? SKY_HORIZON : fog.colour();
        backend.setVec3(program, "uFogColour", colour.x(), colour.y(), colour.z());
        backend.setFloat(program, "uFogDensity", fog == null ? 0 : fog.density());
        backend.setFloat(program, "uFogHeightFalloff", fog == null ? 0 : fog.heightFalloff());
        backend.setFloat(program, "uFogBaseHeight", fog == null ? 0 : fog.baseHeight());
    }

    private ShadowMap shadowMapFor(long entityId, int size) {
        ShadowMap existing = shadowMaps.get(entityId);
        if (existing != null && existing.size() == size) {
            return existing;
        }
        if (existing != null) {
            backend.deleteShadowMap(existing);
        }
        ShadowMap created = backend.createShadowMap(size);
        shadowMaps.put(entityId, created);
        return created;
    }

    private void renderShadowMaps(List<PbrRenderer.DrawItem> casters, List<FrameLight> lights) {
        for (FrameLight light : lights) {
            if (light.shadowMap() == null) {
                continue;
            }
            backend.beginShadowMap(light.shadowMap());
            try {
                backend.setDepthTest(true);
                backend.setDepthMask(true);
                backend.setBlending(false);
                backend.setCullFace(true);
                backend.setPolygonOffset(true, 2.0f, 4.0f);
                backend.useProgram(shadowProgram);
                backend.setMat4(shadowProgram, "uLightViewProjection", light.shadowMatrix().toArray());
                for (PbrRenderer.DrawItem caster : casters) {
                    backend.setMat4(shadowProgram, "uModel", caster.model().toArray());
                    backend.drawMesh(caster.meshHandle());
                }
            } finally {
                backend.setPolygonOffset(false, 0, 0);
                backend.endShadowMap();
            }
        }
    }

    private void ensureInitialized() {
        if (skyProgram < 0) {
            skyProgram = compileProgram("sky.vert", "sky.frag");
        }
        if (shadowProgram < 0) {
            shadowProgram = compileProgram("shadow-depth.vert", "shadow-depth.frag");
        }
        if (skyMesh < 0) {
            skyMesh = backend.createMesh(new RenderBackend.MeshData(
                    new float[]{-1, -1, 0, 3, -1, 0, -1, 3, 0}, null, null, null));
        }
        if (irradianceMapHandle < 0) {
            irradianceMapHandle = backend.uploadTexture(
                    new RenderBackend.TextureSpec(IrradianceMap.WIDTH, IrradianceMap.HEIGHT, false, false),
                    IrradianceMap.generate(SKY_ZENITH, SKY_HORIZON));
        }
    }

    private int compileProgram(String vertexName, String fragmentName) {
        int vertex = backend.compileShader(RenderBackend.ShaderStage.VERTEX, loadShaderBody(vertexName));
        int fragment = backend.compileShader(RenderBackend.ShaderStage.FRAGMENT, loadShaderBody(fragmentName));
        return backend.linkProgram(vertex, fragment,
                Map.of("aPosition", constants.AttributeList.POSITIONS));
    }

    private String loadShaderBody(String name) {
        try (java.io.InputStream in = getClass().getResourceAsStream("/shaders/" + name)) {
            if (in == null) {
                throw new IllegalStateException("Shader not found on the classpath: /shaders/" + name);
            }
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read shader " + name + ": " + e.getMessage(), e);
        }
    }

    void clear() {
        if (skyProgram >= 0) {
            backend.deleteProgram(skyProgram);
            skyProgram = -1;
        }
        if (shadowProgram >= 0) {
            backend.deleteProgram(shadowProgram);
            shadowProgram = -1;
        }
        if (skyMesh >= 0) {
            backend.deleteMesh(skyMesh);
            skyMesh = -1;
        }
        if (irradianceMapHandle >= 0) {
            backend.deleteTexture(irradianceMapHandle);
            irradianceMapHandle = -1;
        }
        for (ShadowMap shadowMap : shadowMaps.values()) {
            backend.deleteShadowMap(shadowMap);
        }
        shadowMaps.clear();
        warnedUnbakedProbes.clear();
    }
}

package renderEngine;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import scene.Entity;
import scene.IrradianceProbe;
import scene.Light;
import scene.Mat4;
import scene.MeshRenderer;
import scene.Scene;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;

/**
 * Deterministically bakes diffuse irradiance from the current,
 * opaque scene geometry. The approximation is one diffuse bounce:
 * emissive, direct-light and procedural-sky lighting are evaluated
 * on each triangle, then projected at each probe into nine real SH
 * basis coefficients.
 */
public final class IrradianceProbeBaker {

    private static final int PROBE_SAMPLE_COUNT = 128;
    private static final int SKY_SAMPLE_COUNT = 32;
    private static final float RAY_EPSILON = 0.001f;
    private static final float PI = (float) Math.PI;
    private static final float[] SH_CONVOLUTION = {
            PI, 2 * PI / 3, 2 * PI / 3, 2 * PI / 3,
            PI / 4, PI / 4, PI / 4, PI / 4, PI / 4
    };

    private final MaterialLibrary materials;
    private final Path assetsRoot;

    public IrradianceProbeBaker(Path assetsRoot) {
        this.assetsRoot = Objects.requireNonNull(assetsRoot, "assetsRoot");
        this.materials = new MaterialLibrary(this.assetsRoot);
    }

    /**
     * Bakes all probes in place and returns their count. Every
     * visible opaque mesh in its current world transform is treated
     * as static; transparent geometry is excluded.
     */
    public int bake(Scene scene) throws IOException {
        Objects.requireNonNull(scene, "scene");
        List<Entity> probes = scene.entitiesWith(IrradianceProbe.class);
        if (probes.size() > IrradianceProbe.MAX_PROBES) {
            throw new IllegalArgumentException("Scene has " + probes.size()
                    + " irradiance probes; maximum is " + IrradianceProbe.MAX_PROBES);
        }
        if (probes.isEmpty()) {
            return 0;
        }
        new TransformSystem().update(scene, 0);

        List<Triangle> triangles = buildTriangles(scene);
        List<BakeLight> lights = buildLights(scene);
        for (Triangle triangle : triangles) {
            triangle.radiance = surfaceRadiance(triangle, triangles, lights);
        }
        for (Entity entity : probes) {
            Transform transform = scene.getComponent(entity, Transform.class);
            if (transform == null) {
                throw new IllegalArgumentException("Irradiance probe '" + scene.nameOf(entity)
                        + "' requires a Transform");
            }
            IrradianceProbe probe = scene.getComponent(entity, IrradianceProbe.class);
            scene.addComponent(entity,
                    probe.withCoefficients(bakeProbe(transform.worldPosition(), triangles, lights)));
        }
        return probes.size();
    }

    private List<Triangle> buildTriangles(Scene scene) throws IOException {
        List<Triangle> triangles = new ArrayList<>();
        for (Entity entity : scene.entitiesWith(MeshRenderer.class, Transform.class)) {
            MeshRenderer renderer = scene.getComponent(entity, MeshRenderer.class);
            if (!renderer.visible()) {
                continue;
            }
            Material material = materials.materialFor(renderer.materialAssetId(), scene.nameOf(entity));
            if (material.isTransparent()) {
                continue;
            }
            Mesh mesh = MeshCache.meshFor(renderer.meshAssetId());
            if (mesh == null) {
                throw new IllegalArgumentException("Cannot bake unknown mesh '"
                        + renderer.meshAssetId() + "' on entity '" + scene.nameOf(entity) + "'");
            }
            TextureData texture = loadTexture(material);
            var data = mesh.data();
            float[] positions = data.positions();
            float[] uvs = data.uvs();
            int[] indices = data.indices();
            Mat4 world = scene.getComponent(entity, Transform.class).worldMatrix();
            for (int i = 0; i < indices.length; i += 3) {
                Vec3 a = world.transformPoint(position(positions, indices[i]));
                Vec3 b = world.transformPoint(position(positions, indices[i + 1]));
                Vec3 c = world.transformPoint(position(positions, indices[i + 2]));
                Vec3 normal = b.subtract(a).cross(c.subtract(a)).normalised();
                if (normal.dot(normal) < 1e-8f) {
                    continue;
                }
                float[] albedo = material.albedoLinear();
                if (texture != null) {
                    float u = (uv(uvs, indices[i], 0) + uv(uvs, indices[i + 1], 0)
                            + uv(uvs, indices[i + 2], 0)) / 3;
                    float v = (uv(uvs, indices[i], 1) + uv(uvs, indices[i + 1], 1)
                            + uv(uvs, indices[i + 2], 1)) / 3;
                    float[] texel = sampleTexture(texture, u, v);
                    for (int channel = 0; channel < 3; channel++) {
                        albedo[channel] *= texel[channel];
                    }
                }
                float wetness = material.wetness();
                float albedoScale = (1 - 0.4f * wetness) * (1 - material.metallic());
                for (int channel = 0; channel < 3; channel++) {
                    albedo[channel] *= albedoScale;
                }
                float[] emissive = material.emissiveLinear();
                for (int channel = 0; channel < 3; channel++) {
                    emissive[channel] *= material.emissiveIntensity();
                }
                triangles.add(new Triangle(a, b, c, normal, albedo, emissive));
            }
        }
        return triangles;
    }

    private TextureData loadTexture(Material material) throws IOException {
        if (material.albedoTexture() == null) {
            return null;
        }
        TextureLoader.LoadedTexture loaded = TextureLoader.load(assetsRoot.resolve(material.albedoTexture()));
        return new TextureData(loaded.width(), loaded.height(), loaded.rgba());
    }

    private List<BakeLight> buildLights(Scene scene) {
        List<BakeLight> result = new ArrayList<>();
        for (Entity entity : scene.entitiesWith(Light.class)) {
            Light light = scene.getComponent(entity, Light.class);
            Transform transform = scene.getComponent(entity, Transform.class);
            Mat4 world = transform == null ? Mat4.IDENTITY : transform.worldMatrix();
            Vec3 direction = world.transformDirection(new Vec3(0, 0, -1)).normalised();
            if (direction.dot(direction) < 1e-8f) {
                direction = light.type() == Light.Type.DIRECTIONAL
                        ? new Vec3(0, -1, 0) : new Vec3(0, 0, -1);
            }
            result.add(new BakeLight(light, world.transformPoint(Vec3.ZERO), direction));
        }
        return result;
    }

    private float[] surfaceRadiance(Triangle surface, List<Triangle> triangles, List<BakeLight> lights) {
        Vec3 normal = surface.normal;
        float[] irradiance = skyIrradiance(normal, lights);
        Vec3 centre = surface.centroid();
        for (BakeLight light : lights) {
            Vec3 toLight;
            float attenuation = 1;
            float maxDistance = Float.POSITIVE_INFINITY;
            if (light.light.type() == Light.Type.DIRECTIONAL) {
                toLight = light.direction.multiply(-1);
            } else {
                Vec3 delta = light.position.subtract(centre);
                float distance = length(delta);
                if (distance <= RAY_EPSILON || distance >= light.light.range()) {
                    continue;
                }
                toLight = delta.multiply(1 / distance);
                maxDistance = distance - RAY_EPSILON;
                float rangeFade = 1 - smoothstep(light.light.range() * 0.9f, light.light.range(), distance);
                attenuation = rangeFade * rangeFade / (1 + distance * distance);
                if (light.light.type() == Light.Type.SPOT) {
                    float cone = light.direction.dot(toLight.multiply(-1));
                    float outer = (float) Math.cos(Math.toRadians(light.light.outerConeDegrees()));
                    float inner = (float) Math.cos(Math.toRadians(light.light.innerConeDegrees()));
                    attenuation *= smoothstep(outer, inner, cone);
                }
            }
            float nDotL = Math.max(0, normal.dot(toLight));
            if (nDotL == 0 || occluded(centre.add(normal.multiply(RAY_EPSILON)),
                    toLight, maxDistance, surface, triangles)) {
                continue;
            }
            Vec3 colour = light.light.colour().multiply(light.light.intensity() * attenuation * nDotL);
            irradiance[0] += colour.x();
            irradiance[1] += colour.y();
            irradiance[2] += colour.z();
        }

        float[] outgoing = new float[3];
        for (int channel = 0; channel < 3; channel++) {
            outgoing[channel] = surface.emissive[channel]
                    + surface.albedo[channel] * irradiance[channel] / PI;
        }
        return outgoing;
    }

    private float[] skyIrradiance(Vec3 normal, List<BakeLight> lights) {
        Vec3 tangent = Math.abs(normal.y()) < 0.99f
                ? new Vec3(0, 1, 0).cross(normal).normalised()
                : new Vec3(1, 0, 0).cross(normal).normalised();
        Vec3 bitangent = normal.cross(tangent).normalised();
        float[] sum = new float[3];
        for (int i = 0; i < SKY_SAMPLE_COUNT; i++) {
            float u = (i + 0.5f) / SKY_SAMPLE_COUNT;
            float v = (float) radicalInverse(i);
            float radius = (float) Math.sqrt(u);
            float phi = 2 * PI * v;
            float localX = radius * (float) Math.cos(phi);
            float localY = radius * (float) Math.sin(phi);
            float localZ = (float) Math.sqrt(1 - u);
            Vec3 direction = tangent.multiply(localX)
                    .add(bitangent.multiply(localY)).add(normal.multiply(localZ)).normalised();
            float[] sky = skyRadiance(direction, lights);
            for (int channel = 0; channel < 3; channel++) {
                sum[channel] += sky[channel];
            }
        }
        for (int channel = 0; channel < 3; channel++) {
            sum[channel] *= PI / SKY_SAMPLE_COUNT;
        }
        return sum;
    }

    private float[] skyRadiance(Vec3 direction, List<BakeLight> lights) {
        float y = clamp((direction.y() + 0.2f) / 0.9f);
        float blend = y * y * (3 - 2 * y);
        float[] radiance = new float[3];
        for (int channel = 0; channel < 3; channel++) {
            float horizon = channel(SceneLighting.SKY_HORIZON, channel);
            float zenith = channel(SceneLighting.SKY_ZENITH, channel);
            radiance[channel] = horizon + (zenith - horizon) * blend;
        }
        for (BakeLight light : lights) {
            if (light.light.type() != Light.Type.DIRECTIONAL) {
                continue;
            }
            float sunCosine = direction.dot(light.direction.multiply(-1));
            float disc = smoothstep(0.99975f, 0.9999f, sunCosine);
            float glow = (float) Math.pow(Math.max(sunCosine, 0), 96) * 0.2f;
            float sunWeight = disc + glow;
            radiance[0] += light.light.colour().x() * light.light.intensity() * sunWeight;
            radiance[1] += light.light.colour().y() * light.light.intensity() * sunWeight;
            radiance[2] += light.light.colour().z() * light.light.intensity() * sunWeight;
            break;
        }
        return radiance;
    }

    private float[] bakeProbe(Vec3 position, List<Triangle> triangles, List<BakeLight> lights) {
        float[][] coefficients = new float[IrradianceProbe.SH_COEFFICIENT_COUNT][3];
        for (int sample = 0; sample < PROBE_SAMPLE_COUNT; sample++) {
            Vec3 direction = sphereDirection(sample, PROBE_SAMPLE_COUNT);
            float[] radiance = traceRadiance(position, direction, triangles, lights);
            float[] basis = shBasis(direction);
            float solidAngle = 4 * PI / PROBE_SAMPLE_COUNT;
            for (int coefficient = 0; coefficient < basis.length; coefficient++) {
                float scale = solidAngle * basis[coefficient] * SH_CONVOLUTION[coefficient];
                for (int channel = 0; channel < 3; channel++) {
                    coefficients[coefficient][channel] += radiance[channel] * scale;
                }
            }
        }
        float[] result = new float[IrradianceProbe.DATA_SIZE];
        for (int coefficient = 0; coefficient < coefficients.length; coefficient++) {
            for (int channel = 0; channel < 3; channel++) {
                result[coefficient * 3 + channel] = coefficients[coefficient][channel];
            }
        }
        return result;
    }

    private float[] traceRadiance(Vec3 origin, Vec3 direction, List<Triangle> triangles, List<BakeLight> lights) {
        Triangle closest = null;
        float closestDistance = Float.POSITIVE_INFINITY;
        for (Triangle triangle : triangles) {
            float distance = intersect(origin, direction, triangle);
            if (distance > RAY_EPSILON && distance < closestDistance) {
                closest = triangle;
                closestDistance = distance;
            }
        }
        if (closest != null) {
            return closest.radiance;
        }
        return skyRadiance(direction, lights);
    }

    private static boolean occluded(Vec3 origin, Vec3 direction, float maxDistance,
                                    Triangle source, List<Triangle> triangles) {
        for (Triangle triangle : triangles) {
            if (triangle != source) {
                float distance = intersect(origin, direction, triangle);
                if (distance > RAY_EPSILON && distance < maxDistance) {
                    return true;
                }
            }
        }
        return false;
    }

    private static float intersect(Vec3 origin, Vec3 direction, Triangle triangle) {
        Vec3 edge1 = triangle.b.subtract(triangle.a);
        Vec3 edge2 = triangle.c.subtract(triangle.a);
        Vec3 p = direction.cross(edge2);
        float determinant = edge1.dot(p);
        if (Math.abs(determinant) < 1e-7f) {
            return -1;
        }
        float inverse = 1 / determinant;
        Vec3 t = origin.subtract(triangle.a);
        float u = t.dot(p) * inverse;
        if (u < 0 || u > 1) {
            return -1;
        }
        Vec3 q = t.cross(edge1);
        float v = direction.dot(q) * inverse;
        if (v < 0 || u + v > 1) {
            return -1;
        }
        return edge2.dot(q) * inverse;
    }

    private static Vec3 sphereDirection(int index, int count) {
        float y = 1 - 2 * (index + 0.5f) / count;
        float radius = (float) Math.sqrt(1 - y * y);
        float angle = (float) (index * Math.PI * (3 - Math.sqrt(5)));
        return new Vec3((float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius);
    }

    private static float[] shBasis(Vec3 direction) {
        float x = direction.x();
        float y = direction.y();
        float z = direction.z();
        return new float[]{
                0.282095f,
                0.488603f * y,
                0.488603f * z,
                0.488603f * x,
                1.092548f * x * y,
                1.092548f * y * z,
                0.315392f * (3 * z * z - 1),
                1.092548f * x * z,
                0.546274f * (x * x - y * y)
        };
    }

    private static Vec3 position(float[] values, int index) {
        int offset = index * 3;
        return new Vec3(values[offset], values[offset + 1], values[offset + 2]);
    }

    private static float uv(float[] values, int index, int channel) {
        return values[index * 2 + channel];
    }

    private static float[] sampleTexture(TextureData texture, float u, float v) {
        ByteBuffer pixels = texture.pixels();
        int width = texture.width();
        int height = texture.height();
        float wrappedU = u - (float) Math.floor(u);
        float wrappedV = v - (float) Math.floor(v);
        int x = Math.min(width - 1, (int) (wrappedU * width));
        int y = Math.min(height - 1, (int) (wrappedV * height));
        int offset = (y * width + x) * 4;
        return Srgb.toLinear(
                Byte.toUnsignedInt(pixels.get(offset)) / 255.0f,
                Byte.toUnsignedInt(pixels.get(offset + 1)) / 255.0f,
                Byte.toUnsignedInt(pixels.get(offset + 2)) / 255.0f);
    }

    private static float channel(Vec3 value, int channel) {
        return switch (channel) {
            case 0 -> value.x();
            case 1 -> value.y();
            default -> value.z();
        };
    }

    private static float length(Vec3 value) {
        return (float) Math.sqrt(value.dot(value));
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = clamp((value - edge0) / (edge1 - edge0));
        return t * t * (3 - 2 * t);
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }

    private static double radicalInverse(int bits) {
        return Integer.toUnsignedLong(Integer.reverse(bits)) * 0x1.0p-32;
    }

    private record BakeLight(Light light, Vec3 position, Vec3 direction) {
    }

    private record TextureData(int width, int height, ByteBuffer pixels) {
    }

    private static final class Triangle {
        private final Vec3 a;
        private final Vec3 b;
        private final Vec3 c;
        private final Vec3 normal;
        private final float[] albedo;
        private final float[] emissive;
        private float[] radiance;

        private Triangle(Vec3 a, Vec3 b, Vec3 c, Vec3 normal, float[] albedo, float[] emissive) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.normal = normal;
            this.albedo = albedo;
            this.emissive = emissive;
        }

        private Vec3 centroid() {
            return a.add(b).add(c).multiply(1.0f / 3);
        }
    }
}

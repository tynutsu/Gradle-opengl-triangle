package renderEngine;

import java.nio.ByteBuffer;

import scene.Vec3;

/** Cosine-convolved lookup map for the procedural gradient environment. */
final class IrradianceMap {

    static final int WIDTH = 64;
    static final int HEIGHT = 32;
    private static final int SAMPLE_COUNT = 64;

    private IrradianceMap() {
    }

    static ByteBuffer generate(Vec3 zenith, Vec3 horizon) {
        ByteBuffer pixels = ByteBuffer.allocateDirect(WIDTH * HEIGHT * 4);
        for (int y = 0; y < HEIGHT; y++) {
            double latitude = (y + 0.5) / HEIGHT * Math.PI - Math.PI / 2;
            for (int x = 0; x < WIDTH; x++) {
                double azimuth = (x + 0.5) / WIDTH * Math.PI * 2;
                Vec3 normal = new Vec3(
                        (float) (Math.cos(latitude) * Math.cos(azimuth)),
                        (float) Math.sin(latitude),
                        (float) (Math.cos(latitude) * Math.sin(azimuth)));
                Vec3 tangent = Math.abs(normal.y()) > 0.99f
                        ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0).cross(normal).normalised();
                Vec3 bitangent = normal.cross(tangent).normalised();
                float red = 0;
                float green = 0;
                float blue = 0;
                for (int sample = 0; sample < SAMPLE_COUNT; sample++) {
                    float radius = (float) Math.sqrt((sample + 0.5f) / SAMPLE_COUNT);
                    float phi = (float) (2 * Math.PI * radicalInverse(sample));
                    float localX = radius * (float) Math.cos(phi);
                    float localY = radius * (float) Math.sin(phi);
                    float localZ = (float) Math.sqrt(Math.max(0, 1 - localX * localX - localY * localY));
                    Vec3 direction = tangent.multiply(localX)
                            .add(bitangent.multiply(localY))
                            .add(normal.multiply(localZ));
                    float blend = smoothstep(-0.2f, 0.7f, direction.y());
                    red += mix(horizon.x(), zenith.x(), blend);
                    green += mix(horizon.y(), zenith.y(), blend);
                    blue += mix(horizon.z(), zenith.z(), blend);
                }
                pixels.put((byte) Math.round(clamp(red / SAMPLE_COUNT) * 255));
                pixels.put((byte) Math.round(clamp(green / SAMPLE_COUNT) * 255));
                pixels.put((byte) Math.round(clamp(blue / SAMPLE_COUNT) * 255));
                pixels.put((byte) 255);
            }
        }
        return pixels.flip();
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = clamp((value - edge0) / (edge1 - edge0));
        return t * t * (3 - 2 * t);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(value, 1));
    }

    private static double radicalInverse(int bits) {
        bits = (bits << 16) | (bits >>> 16);
        bits = ((bits & 0x55555555) << 1) | ((bits & 0xAAAAAAAA) >>> 1);
        bits = ((bits & 0x33333333) << 2) | ((bits & 0xCCCCCCCC) >>> 2);
        bits = ((bits & 0x0F0F0F0F) << 4) | ((bits & 0xF0F0F0F0) >>> 4);
        bits = ((bits & 0x00FF00FF) << 8) | ((bits & 0xFF00FF00) >>> 8);
        return bits * 2.3283064365386963e-10;
    }
}

package renderEngine;

import java.nio.ByteBuffer;

/** CPU-generated split-sum GGX integration lookup texture. */
final class BrdfLut {

    static final int SIZE = 128;
    private static final int SAMPLE_COUNT = 64;

    private BrdfLut() {
    }

    static ByteBuffer generate() {
        ByteBuffer pixels = ByteBuffer.allocateDirect(SIZE * SIZE * 4);
        for (int y = 0; y < SIZE; y++) {
            float roughness = Math.max(0.045f, (y + 0.5f) / SIZE);
            for (int x = 0; x < SIZE; x++) {
                float nDotV = Math.max(0.001f, (x + 0.5f) / SIZE);
                float[] integrated = integrate(nDotV, roughness);
                pixels.put((byte) Math.round(clamp(integrated[0]) * 255));
                pixels.put((byte) Math.round(clamp(integrated[1]) * 255));
                pixels.put((byte) 0);
                pixels.put((byte) 255);
            }
        }
        return pixels.flip();
    }

    private static float[] integrate(float nDotV, float roughness) {
        float viewX = (float) Math.sqrt(Math.max(0, 1 - nDotV * nDotV));
        float[] view = {viewX, 0, nDotV};
        float a = 0;
        float b = 0;
        float k = roughness * roughness * 0.5f;
        for (int i = 0; i < SAMPLE_COUNT; i++) {
            float xiX = (float) i / SAMPLE_COUNT;
            float xiY = radicalInverse(i);
            float phi = (float) (2 * Math.PI * xiX);
            float alpha = roughness * roughness;
            float alphaSquared = alpha * alpha;
            float cosTheta = (float) Math.sqrt((1 - xiY)
                    / (1 + (alphaSquared - 1) * xiY));
            float sinTheta = (float) Math.sqrt(Math.max(0, 1 - cosTheta * cosTheta));
            float[] half = {
                    (float) Math.cos(phi) * sinTheta,
                    (float) Math.sin(phi) * sinTheta,
                    cosTheta
            };
            float vDotH = Math.max(dot(view, half), 0);
            float[] light = {
                    2 * vDotH * half[0] - view[0],
                    2 * vDotH * half[1] - view[1],
                    2 * vDotH * half[2] - view[2]
            };
            float nDotL = Math.max(light[2], 0);
            float nDotH = Math.max(half[2], 0);
            if (nDotL > 0 && nDotH > 0 && vDotH > 0) {
                float geometry = geometrySchlick(nDotV, k) * geometrySchlick(nDotL, k);
                float visibility = geometry * vDotH / Math.max(nDotH * nDotV, 0.0001f);
                float fresnel = (float) Math.pow(1 - vDotH, 5);
                a += (1 - fresnel) * visibility;
                b += fresnel * visibility;
            }
        }
        return new float[]{a / SAMPLE_COUNT, b / SAMPLE_COUNT};
    }

    private static float geometrySchlick(float nDot, float k) {
        return nDot / (nDot * (1 - k) + k);
    }

    private static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static float radicalInverse(int bits) {
        bits = (bits << 16) | (bits >>> 16);
        bits = ((bits & 0x55555555) << 1) | ((bits & 0xAAAAAAAA) >>> 1);
        bits = ((bits & 0x33333333) << 2) | ((bits & 0xCCCCCCCC) >>> 2);
        bits = ((bits & 0x0F0F0F0F) << 4) | ((bits & 0xF0F0F0F0) >>> 4);
        bits = ((bits & 0x00FF00FF) << 8) | ((bits & 0xFF00FF00) >>> 8);
        return bits * 2.3283064e-10f;
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(value, 1));
    }
}

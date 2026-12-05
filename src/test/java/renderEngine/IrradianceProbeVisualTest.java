package renderEngine;

import java.nio.ByteBuffer;
import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;

import core.render.DesktopGlBackend;
import core.render.RenderBackend.Context;
import scene.Camera;
import scene.Entity;
import scene.IrradianceProbe;
import scene.MeshRenderer;
import scene.Scene;
import scene.Transform;
import scene.TransformSystem;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.glReadPixels;

@Tag("integration")
@Tag("visual")
class IrradianceProbeVisualTest {

    private static final int WIDTH = 512;
    private static final int HEIGHT = 288;

    @Test
    void probesChangeSpatialLightingSmoothlyAndFallBackOutsideCoverage() {
        DesktopGlBackend backend = new DesktopGlBackend();
        Context context;
        try {
            context = backend.createContext(WIDTH, HEIGHT, "IrradianceProbeVisualTest", false);
        } catch (IllegalStateException e) {
            assumeTrue(false, "No display for GL test: " + e.getMessage());
            throw new AssertionError("unreachable");
        }

        PbrRenderer renderer = null;
        try {
            Scene scene = new Scene("Probe interpolation");
            Entity cameraEntity = scene.createEntity("Camera");
            Transform cameraTransform = new Transform(new Vec3(-1.4f, 0, 4), Vec3.ZERO, Vec3.ONE);
            scene.addComponent(cameraEntity, cameraTransform);
            scene.addComponent(cameraEntity, new Camera(
                    Camera.Projection.PERSPECTIVE, 45, 5, 0.1f, 100, true));

            Entity dynamicQuad = scene.createEntity("Dynamic quad");
            Transform quadTransform = new Transform(new Vec3(-1.4f, 0, 0), Vec3.ZERO, new Vec3(1.5f, 1.5f, 1));
            scene.addComponent(dynamicQuad, quadTransform);
            scene.addComponent(dynamicQuad, new MeshRenderer("primitive:quad", "material:white", true, 0));

            addProbe(scene, "Warm probe", -1.5f, new float[]{0.9f, 0.04f, 0.02f});
            addProbe(scene, "Cool probe", 1.5f, new float[]{0.02f, 0.04f, 0.9f});
            TransformSystem transforms = new TransformSystem();
            transforms.update(scene, 0);
            renderer = new PbrRenderer(backend, Path.of("assets"));

            int[] left = renderCentre(renderer, scene, context, cameraTransform, quadTransform, transforms, -1.4f);
            int[] middle = null;
            int[] right = null;
            int[] previous = left;
            for (int step = 1; step <= 8; step++) {
                float x = -1.4f + step * 0.35f;
                int[] current = renderCentre(renderer, scene, context,
                        cameraTransform, quadTransform, transforms, x);
                assertTrue(maxLinearChannelDelta(previous, current) < 0.30f,
                        "probe blend should change smoothly at x=" + x
                                + ": " + rgb(previous) + " to " + rgb(current));
                if (step == 4) {
                    middle = current;
                }
                if (step == 8) {
                    right = current;
                }
                previous = current;
            }
            int[] outside = renderCentre(renderer, scene, context, cameraTransform, quadTransform, transforms, 10);

            assertTrue(left[0] > left[2] + 80, "left region should use the warm probe: " + rgb(left));
            assertTrue(right[2] > right[0] + 80, "right region should use the cool probe: " + rgb(right));
            assertTrue(middle[0] < left[0] && middle[2] < right[2],
                    "the middle should blend between its neighbours: left " + rgb(left)
                            + ", middle " + rgb(middle) + ", right " + rgb(right));
            assertTrue(outside[2] > outside[0],
                    "outside probe coverage should use the blue global environment: " + rgb(outside));
        } finally {
            if (renderer != null) {
                renderer.clear();
            }
            context.close();
        }
    }

    private static void addProbe(Scene scene, String name, float x, float[] irradiance) {
        float[] coefficients = new float[IrradianceProbe.DATA_SIZE];
        coefficients[0] = irradiance[0] / 0.282095f;
        coefficients[1] = irradiance[1] / 0.282095f;
        coefficients[2] = irradiance[2] / 0.282095f;
        Entity entity = scene.createEntity(name);
        scene.addComponent(entity, new Transform(new Vec3(x, 0, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(entity, new IrradianceProbe(3, coefficients));
    }

    private static int[] renderCentre(PbrRenderer renderer, Scene scene, Context context,
                                      Transform camera, Transform quad, TransformSystem transforms, float x) {
        camera.setPosition(new Vec3(x, 0, 4));
        quad.setPosition(new Vec3(x, 0, 0));
        transforms.update(scene, 0);
        renderer.render(scene, context);
        glFinish();
        glPixelStorei(GL_PACK_ALIGNMENT, 1);
        ByteBuffer pixels = BufferUtils.createByteBuffer(WIDTH * HEIGHT * 4);
        glReadPixels(0, 0, WIDTH, HEIGHT, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        int offset = ((HEIGHT / 2) * WIDTH + WIDTH / 2) * 4;
        return new int[]{Byte.toUnsignedInt(pixels.get(offset)),
                Byte.toUnsignedInt(pixels.get(offset + 1)),
                Byte.toUnsignedInt(pixels.get(offset + 2))};
    }

    private static String rgb(int[] colour) {
        return "(" + colour[0] + ", " + colour[1] + ", " + colour[2] + ")";
    }

    private static float maxLinearChannelDelta(int[] left, int[] right) {
        return Math.max(Math.abs(toLinear(left[0]) - toLinear(right[0])),
                Math.max(Math.abs(toLinear(left[1]) - toLinear(right[1])),
                        Math.abs(toLinear(left[2]) - toLinear(right[2]))));
    }

    private static float toLinear(int srgb) {
        float value = srgb / 255.0f;
        return value <= 0.04045f ? value / 12.92f
                : (float) Math.pow((value + 0.055f) / 1.055f, 2.4);
    }
}

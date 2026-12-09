package renderEngine;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import scene.Camera;
import scene.CameraSystem;
import scene.Mat4;
import scene.Vec3;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class LightingMathTest {

    @Test
    void frustumCullsRemoteBoundsButKeepsVisibleBounds() {
        Camera camera = new Camera();
        Mat4 view = Mat4.lookAt(new Vec3(0, 0, 5), Vec3.ZERO, new Vec3(0, 1, 0));
        Frustum frustum = Frustum.from(camera.projectionMatrix(16.0f / 9.0f).multiply(view));
        Mesh.Bounds bounds = new Mesh.Bounds(new Vec3(-0.5f, -0.5f, -0.5f),
                new Vec3(0.5f, 0.5f, 0.5f));

        assertTrue(frustum.intersects(bounds, Mat4.IDENTITY));
        assertFalse(frustum.intersects(bounds, Mat4.translation(new Vec3(100, 0, 0))));
        assertFalse(frustum.intersects(bounds, Mat4.translation(new Vec3(0, 0, -200))));
    }

    @Test
    void directionalShadowProjectionContainsCameraFrustumCorners() {
        Camera camera = new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 20, true);
        float aspect = 16.0f / 9.0f;
        Vec3 eye = new Vec3(0, 2, 7);
        Mat4 view = Mat4.lookAt(eye, new Vec3(0, 1, 0), new Vec3(0, 1, 0));
        CameraSystem.ResolvedCamera resolved = new CameraSystem.ResolvedCamera(
                camera, view, camera.projectionMatrix(aspect));
        Mat4 shadow = ShadowCamera.directional(resolved, aspect, new Vec3(-0.3f, -1, -0.4f), 1024);
        float[] matrix = shadow.toArray();
        float[] viewValues = view.toArray();
        Vec3 right = new Vec3(viewValues[0], viewValues[4], viewValues[8]).normalised();
        Vec3 up = new Vec3(viewValues[1], viewValues[5], viewValues[9]).normalised();
        Vec3 forward = new Vec3(-viewValues[2], -viewValues[6], -viewValues[10]).normalised();
        float tanHalfFov = (float) Math.tan(Math.toRadians(camera.fovDegrees() / 2));

        for (float distance : new float[]{camera.near(), camera.far()}) {
            float halfHeight = tanHalfFov * distance;
            Vec3 center = eye.add(forward.multiply(distance));
            for (int xSign : new int[]{-1, 1}) {
                for (int ySign : new int[]{-1, 1}) {
                    Vec3 corner = center
                            .add(right.multiply(xSign * halfHeight * aspect))
                            .add(up.multiply(ySign * halfHeight));
                    float clipX = matrix[0] * corner.x() + matrix[4] * corner.y()
                            + matrix[8] * corner.z() + matrix[12];
                    float clipY = matrix[1] * corner.x() + matrix[5] * corner.y()
                            + matrix[9] * corner.z() + matrix[13];
                    float clipZ = matrix[2] * corner.x() + matrix[6] * corner.y()
                            + matrix[10] * corner.z() + matrix[14];
                    float clipW = matrix[3] * corner.x() + matrix[7] * corner.y()
                            + matrix[11] * corner.z() + matrix[15];
                    assertTrue(Math.abs(clipX / clipW) <= 1.001f);
                    assertTrue(Math.abs(clipY / clipW) <= 1.001f);
                    assertTrue(Math.abs(clipZ / clipW) <= 1.001f);
                }
            }
        }
    }

    @Test
    void opaqueDrawsSortNearToFar() {
        PbrRenderer.DrawItem near = new PbrRenderer.DrawItem(1, Material.WHITE, Mat4.IDENTITY, 1, 1.0f);
        PbrRenderer.DrawItem far = new PbrRenderer.DrawItem(2, Material.WHITE, Mat4.IDENTITY, 9, 1.0f);
        PbrRenderer.DrawItem middle = new PbrRenderer.DrawItem(3, Material.WHITE, Mat4.IDENTITY, 4, 1.0f);
        List<PbrRenderer.DrawItem> items = new ArrayList<>(List.of(far, near, middle));

        PbrRenderer.sortOpaque(items);

        assertEquals(List.of(near, middle, far), items);
    }
}

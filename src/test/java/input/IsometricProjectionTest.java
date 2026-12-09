package input;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import scene.Camera;
import scene.CameraMode;
import scene.CameraPose;
import scene.Mat4;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the isometric projection (Chapter 15 §15.4/§15.9)
 * — a cube at the origin projects with its three visible faces
 * equally foreshortened (within 1%), the dimetric option is the
 * arctan(1/2) elevation, and halving the ortho size halves the
 * visible height. Pure matrix maths over the controller's pose;
 * no GL context.
 */
@Tag("unit")
class IsometricProjectionTest {

    private static final float EPSILON = 1e-3f;

    private static IsometricCameraController controllerAtOrigin() {
        PlayerController player = new PlayerController();
        player.spawn(new Vec3(0, PlayerController.EYE_HEIGHT, 0), new Vec3(0, 0, -1));
        IsometricCameraController controller = new IsometricCameraController(player);
        controller.snapToPlayer();
        return controller;
    }

    /** The projected length of an edge, in NDC (the cube is 1 m, the ortho size 10 m). */
    private static float projectedLength(Mat4 viewProjection, Vec3 from, Vec3 to) {
        float[] a = viewProjection.transformClip(from);
        float[] b = viewProjection.transformClip(to);
        float dx = b[0] / b[3] - a[0] / a[3];
        float dy = b[1] / b[3] - a[1] / a[3];
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** The projected slope (|dy/dx|) of an edge, in NDC. */
    private static float projectedSlope(Mat4 viewProjection, Vec3 from, Vec3 to) {
        float[] a = viewProjection.transformClip(from);
        float[] b = viewProjection.transformClip(to);
        float dx = b[0] / b[3] - a[0] / a[3];
        float dy = b[1] / b[3] - a[1] / a[3];
        return Math.abs(dy / dx);
    }

    private static Mat4 viewProjection(IsometricCameraController controller, float aspect) {
        CameraPose pose = controller.pose();
        Camera camera = new Camera(Camera.Projection.ORTHOGRAPHIC, 60,
                controller.orthoHalfHeight(), 0.1f, 100, false, CameraMode.ISOMETRIC);
        return camera.projectionMatrix(aspect).multiply(pose.viewMatrix());
    }

    @Test
    void trueIsometricForeshortensThreeFacesEqually() {
        IsometricCameraController controller = controllerAtOrigin();
        // Aspect 1: with a square frame the NDC lengths are
        // the view-space lengths scaled by 1 / half-height,
        // so equal foreshortening reads as equal NDC lengths.
        Mat4 viewProjection = viewProjection(controller, 1.0f);
        // The cube corner facing the camera, and its three edges.
        Vec3 corner = new Vec3(0.5f, 0.5f, 0.5f);
        float xEdge = projectedLength(viewProjection, corner, new Vec3(-0.5f, 0.5f, 0.5f));
        float yEdge = projectedLength(viewProjection, corner, new Vec3(0.5f, -0.5f, 0.5f));
        float zEdge = projectedLength(viewProjection, corner, new Vec3(0.5f, 0.5f, -0.5f));
        // True isometric (Chapter 15 §15.4): the three axes are
        // equally foreshortened — within 1% (the §15.9 test).
        assertTrue(xEdge > 0, "the X edge must be visible");
        assertEquals(xEdge, yEdge, xEdge * 0.01f);
        assertEquals(xEdge, zEdge, xEdge * 0.01f);
    }

    @Test
    void trueIsometricPitchIsArcsinTan30() {
        IsometricCameraController controller = controllerAtOrigin();
        assertEquals(IsometricCameraController.Angle.TRUE_ISO, controller.angle());
        assertEquals(35.2643897f, IsometricCameraController.TRUE_ISO_PITCH_DEGREES, 1e-4f);
        // The pose looks down at that pitch: the forward's
        // vertical component is -sin(35.264°).
        assertEquals(-Math.sin(Math.toRadians(35.2643897)), controller.pose().forward().y(), 1e-4f);
    }

    @Test
    void dimetricPitchIsArctanOneHalf() {
        IsometricCameraController controller = controllerAtOrigin();
        controller.setAngle(IsometricCameraController.Angle.DIMETRIC_2_1);
        assertEquals(26.5650512f, IsometricCameraController.DIMETRIC_PITCH_DEGREES, 1e-4f);
        // Aspect 1, as above: the NDC slope is the screen slope.
        Mat4 viewProjection = viewProjection(controller, 1.0f);
        Vec3 corner = new Vec3(0.5f, 0.5f, 0.5f);
        float xEdge = projectedLength(viewProjection, corner, new Vec3(-0.5f, 0.5f, 0.5f));
        float zEdge = projectedLength(viewProjection, corner, new Vec3(0.5f, 0.5f, -0.5f));
        // The horizontal axes stay equally foreshortened, and
        // the projected X edge runs at sin(26.565°) — the
        // geometric consequence of the arctan(1/2) elevation
        // (see ADR 0018: the tile it draws is √5:1, not 2:1 —
        // a literal 2:1 tile would need 30°, which the issue
        // explicitly rejects).
        assertEquals(xEdge, zEdge, xEdge * 0.01f);
        assertEquals((float) Math.sin(Math.toRadians(26.5650512)),
                projectedSlope(viewProjection, corner, new Vec3(-0.5f, 0.5f, 0.5f)), 0.01f);
    }

    @Test
    void halvingOrthoSizeHalvesTheVisibleHeight() {
        IsometricCameraController controller = controllerAtOrigin();
        float aspect = 16.0f / 9.0f;
        Camera atTen = new Camera(Camera.Projection.ORTHOGRAPHIC, 60,
                controller.orthoHalfHeight(), 0.1f, 100, false, CameraMode.ISOMETRIC);
        controller.setOrthoHalfHeight(5);
        Camera atFive = new Camera(Camera.Projection.ORTHOGRAPHIC, 60,
                controller.orthoHalfHeight(), 0.1f, 100, false, CameraMode.ISOMETRIC);
        // The projection's vertical scale is 1 / half-height:
        // halving the size doubles the scale, so the same world
        // height fills twice the screen — the visible height
        // halves (§15.9: ortho zoom, asserted via the matrix).
        assertEquals(2 * atTen.projectionMatrix(aspect).toArray()[5],
                atFive.projectionMatrix(aspect).toArray()[5], EPSILON);
    }
}

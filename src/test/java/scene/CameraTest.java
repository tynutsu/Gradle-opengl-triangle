package scene;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the Camera component and CameraSystem — projection
 * matrices, view matrices, the default camera, and the "no
 * camera" fallback. Pure maths; no GL context. The numbers
 * below are hand-computed from the perspective / orthographic /
 * lookAt formulas, not copied from the implementation.
 */
@Tag("unit")
class CameraTest {

    private static final float EPSILON = 1e-5f;

    @Test
    void defaultCameraIsAPerspectiveMainCamera() {
        Camera camera = new Camera();
        assertEquals(Camera.Projection.PERSPECTIVE, camera.projection());
        assertEquals(60.0f, camera.fovDegrees(), EPSILON);
        assertEquals(0.1f, camera.near(), EPSILON);
        assertEquals(100.0f, camera.far(), EPSILON);
        assertTrue(camera.isMain());
        assertEquals(CameraMode.FIRST_PERSON, camera.mode());
    }

    @Test
    void modeIsAPropertyOfTheCamera() {
        Camera thirdPerson = new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, false,
                CameraMode.THIRD_PERSON);
        assertEquals(CameraMode.THIRD_PERSON, thirdPerson.mode());
        Camera firstPerson = new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, false,
                CameraMode.FIRST_PERSON);
        assertFalse(thirdPerson.equals(firstPerson));
        assertEquals(firstPerson, new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0.1f, 100, false,
                CameraMode.FIRST_PERSON));
    }

    @Test
    void nonPositiveNearIsClampedToTheDefault() {
        Camera zero = new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 0, 100, true);
        assertEquals(Camera.DEFAULT_NEAR, zero.near(), EPSILON);
        Camera negative = new Camera(Camera.Projection.PERSPECTIVE, 60, 5, -2, 100, true);
        assertEquals(Camera.DEFAULT_NEAR, negative.near(), EPSILON);
    }

    @Test
    void farNotGreaterThanNearIsClampedToTheDefault() {
        Camera camera = new Camera(Camera.Projection.PERSPECTIVE, 60, 5, 1, 1, true);
        assertEquals(Camera.DEFAULT_FAR, camera.far(), EPSILON);
    }

    @Test
    void perspectiveMatrixMatchesTheHandComputedValues() {
        // fov 90, aspect 1, near 0.1, far 100: focal length 1,
        // m[10] = (100.1)/(0.1-100) = -1.002002, m[14] = 20/(0.1-100) = -0.2002002.
        Mat4 projection = Mat4.perspective(90, 1, 0.1f, 100);
        float[] m = projection.toArray();
        assertEquals(1.0f, m[0], EPSILON);
        assertEquals(1.0f, m[5], EPSILON);
        assertEquals(-1.002002f, m[10], 1e-4f);
        assertEquals(-1.0f, m[11], EPSILON);
        assertEquals(-0.2002002f, m[14], 1e-4f);
        assertEquals(0.0f, m[15], EPSILON);
    }

    @Test
    void perspectiveMatrixRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> Mat4.perspective(0, 1, 0.1f, 100));
        assertThrows(IllegalArgumentException.class, () -> Mat4.perspective(90, 0, 0.1f, 100));
        assertThrows(IllegalArgumentException.class, () -> Mat4.perspective(90, 1, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> Mat4.perspective(90, 1, 100, 100));
    }

    @Test
    void orthographicMatrixMatchesTheHandComputedValues() {
        // half-height 5, aspect 2 (visible width 20), near 0.1, far 100.
        Mat4 projection = Mat4.orthographic(5, 2, 0.1f, 100);
        float[] m = projection.toArray();
        assertEquals(0.1f, m[0], EPSILON);
        assertEquals(0.2f, m[5], EPSILON);
        assertEquals(-2.0f / 99.9f, m[10], 1e-5f);
        assertEquals(-100.1f / 99.9f, m[14], 1e-5f);
        assertEquals(1.0f, m[15], EPSILON);
    }

    @Test
    void lookAtFromFiveMetresBackMapsTheEyeToTheOrigin() {
        Mat4 view = Mat4.lookAt(new Vec3(0, 0, 5), Vec3.ZERO, new Vec3(0, 1, 0));
        Vec3 eyeInView = view.transformPoint(new Vec3(0, 0, 5));
        assertTrue(eyeInView.epsilonEquals(Vec3.ZERO, EPSILON));
        // A point one metre in front of the camera maps to z = -1.
        Vec3 inFront = view.transformPoint(new Vec3(0, 0, 4));
        assertTrue(inFront.epsilonEquals(new Vec3(0, 0, -1), EPSILON));
    }

    @Test
    void cameraSystemResolvesTheMainCameraFromItsEntity() {
        Scene scene = new Scene("Camera Scene");
        Entity cameraEntity = scene.createEntity("Main Camera");
        scene.addComponent(cameraEntity, new Transform(new Vec3(0, 1.6f, 5), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(cameraEntity, new Camera());
        // World matrices are cached until the transform system
        // runs (Main does this every frame, before rendering).
        new TransformSystem().update(scene, 0);
        // A second, non-main camera must not win.
        Entity other = scene.createEntity("Other Camera");
        scene.addComponent(other, new Transform(new Vec3(10, 10, 10), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(other, new Camera(Camera.Projection.ORTHOGRAPHIC, 60, 5, 0.1f, 100, false));

        CameraSystem.ResolvedCamera resolved = CameraSystem.resolve(scene, 16.0f / 9.0f);
        assertTrue(resolved.camera().isMain());
        // The camera's own position maps to the origin in view space.
        Vec3 eyeInView = resolved.view().transformPoint(new Vec3(0, 1.6f, 5));
        assertTrue(eyeInView.epsilonEquals(Vec3.ZERO, 1e-4f));
        // A point one metre in front of the camera (down -Z) maps to z = -1.
        Vec3 inFront = resolved.view().transformPoint(new Vec3(0, 1.6f, 4));
        assertTrue(inFront.epsilonEquals(new Vec3(0, 0, -1), 1e-4f));
    }

    @Test
    void cameraSystemYawRotatesTheViewDirection() {
        Scene scene = new Scene("Yaw Scene");
        Entity cameraEntity = scene.createEntity("Main Camera");
        // Yaw 90 degrees: the camera looks down -X instead of -Z.
        scene.addComponent(cameraEntity, new Transform(new Vec3(0, 1.6f, 5), new Vec3(0, 90, 0), Vec3.ONE));
        scene.addComponent(cameraEntity, new Camera());
        new TransformSystem().update(scene, 0);

        CameraSystem.ResolvedCamera resolved = CameraSystem.resolve(scene, 1.0f);
        Vec3 inFront = resolved.view().transformPoint(new Vec3(-1, 1.6f, 5));
        assertTrue(inFront.epsilonEquals(new Vec3(0, 0, -1), 1e-4f));
    }

    @Test
    void cameraSystemFallsBackToTheDefaultCameraWhenTheSceneHasNone() {
        Scene scene = new Scene("No Camera Scene");
        CameraSystem.ResolvedCamera resolved = CameraSystem.resolve(scene, 1.0f);
        assertEquals(Camera.DEFAULT, resolved.camera());
        Vec3 eyeInView = resolved.view().transformPoint(Camera.DEFAULT_POSITION);
        assertTrue(eyeInView.epsilonEquals(Vec3.ZERO, 1e-4f));
    }

    @Test
    void cameraWithoutTransformIsTreatedAsSittingAtTheOrigin() {
        Scene scene = new Scene("Transformless Camera");
        Entity cameraEntity = scene.createEntity("Main Camera");
        scene.addComponent(cameraEntity, new Camera());
        CameraSystem.ResolvedCamera resolved = CameraSystem.resolve(scene, 1.0f);
        assertFalse(resolved.camera().projectionMatrix(1.0f).equals(Mat4.IDENTITY));
        Vec3 eyeInView = resolved.view().transformPoint(Vec3.ZERO);
        assertTrue(eyeInView.epsilonEquals(Vec3.ZERO, EPSILON));
    }
}

package scene;

import java.util.Objects;

/**
 * A camera on an entity (Chapter 03 §3.2.1). The camera's position
 * and orientation come from its entity's {@link Transform}; this
 * component holds only the projection. The camera looks down its
 * entity's local −Z axis, right-handed, Y-up.
 *
 * <p>Two projection modes exist. Perspective is the default for a
 * 3D view: {@code fovDegrees} is the vertical field of view. An
 * orthographic camera uses {@code orthoHalfHeight} — half the
 * visible height in metres — and is what an isometric view uses
 * (Chapter 02 §2.3.1: the engine supports both first-person and
 * isometric games, and an isometric view is an orthographic camera
 * at a fixed angle).</p>
 *
 * <p>At most one camera in a scene is {@code isMain}; the main
 * camera is the one the renderer draws through. A scene with no
 * camera at all still renders — the renderer falls back to the
 * documented default camera (Chapter 03 §3.2.1) instead of
 * rendering nothing. Two main cameras is a load-time error:
 * the loader cannot guess which view the author meant.</p>
 *
 * <p>Clarification (Issue 18, Chapter 15 §15.4a): exactly one
 * camera may have {@code isMain = true}, and any number of
 * cameras may have {@code isMain = false}. The non-main cameras
 * are the mode cameras: each carries a {@link CameraMode}, and
 * the {@code CameraDirector} (input package) chooses between
 * them by mode — a level can start first-person and switch to
 * third-person for a cutscene, and the switch is data, not a
 * reload. A camera with no mode in the scene file is
 * first-person.</p>
 *
 * <p>{@code near} must be greater than 0 — a near plane at or
 * behind the camera makes the projection matrix undefined. A
 * non-positive near (or a near not less than far) is clamped at
 * load time to the default near with a WARN (SceneSerializer),
 * never a crash; the renderer itself never sees an invalid
 * near because {@link #near()} returns the clamped value.</p>
 */
public final class Camera implements Component {

    /** The projection modes a camera can use. */
    public enum Projection {
        /** Perspective: objects shrink with distance. */
        PERSPECTIVE,
        /** Orthographic: no perspective — an isometric view. */
        ORTHOGRAPHIC
    }

    /** The default near plane in metres. */
    public static final float DEFAULT_NEAR = 0.1f;
    /** The default far plane in metres. */
    public static final float DEFAULT_FAR = 100.0f;
    /** The default vertical field of view in degrees. */
    public static final float DEFAULT_FOV_DEGREES = 60.0f;
    /** The default orthographic half-height in metres. */
    public static final float DEFAULT_ORTHO_HALF_HEIGHT = 5.0f;

    /**
     * The default camera, used when a scene has no camera at all
     * (Chapter 03 §3.2.1): a perspective camera at (0, 1.6, 5)
     * looking at the origin — eye height, five metres back, so the
     * reference scene's ground plane and primitives are in view.
     * Its transform is fixed; it is not part of the scene.
     */
    public static final Camera DEFAULT = new Camera(Projection.PERSPECTIVE,
            DEFAULT_FOV_DEGREES, DEFAULT_ORTHO_HALF_HEIGHT, DEFAULT_NEAR, DEFAULT_FAR, true);
    /** The default camera's position, matching {@link #DEFAULT}. */
    public static final Vec3 DEFAULT_POSITION = new Vec3(0, 1.6f, 5);
    /** The point the default camera looks at: the origin. */
    public static final Vec3 DEFAULT_TARGET = Vec3.ZERO;
    /** The default camera's up direction. */
    public static final Vec3 DEFAULT_UP = new Vec3(0, 1, 0);

    private final Projection projection;
    private final float fovDegrees;
    private final float orthoHalfHeight;
    private final float near;
    private final float far;
    private final boolean isMain;
    private final CameraMode mode;

    /** A main perspective camera with the defaults, in first-person mode. */
    public Camera() {
        this(Projection.PERSPECTIVE, DEFAULT_FOV_DEGREES, DEFAULT_ORTHO_HALF_HEIGHT,
                DEFAULT_NEAR, DEFAULT_FAR, true, CameraMode.FIRST_PERSON);
    }

    /** A camera in first-person mode (Chapter 15 §15.2: the mode is a property of the camera entity). */
    public Camera(Projection projection, float fovDegrees, float orthoHalfHeight,
                  float near, float far, boolean isMain) {
        this(projection, fovDegrees, orthoHalfHeight, near, far, isMain, CameraMode.FIRST_PERSON);
    }

    public Camera(Projection projection, float fovDegrees, float orthoHalfHeight,
                  float near, float far, boolean isMain, CameraMode mode) {
        this.projection = Objects.requireNonNull(projection, "projection");
        this.fovDegrees = fovDegrees;
        this.orthoHalfHeight = orthoHalfHeight;
        // The plan's "near > 0" rule (Chapter 03 §3.2.1): a
        // non-positive near is clamped here, so no caller can
        // build a camera whose projection matrix is undefined.
        // The serializer logs a WARN when it has to clamp.
        this.near = near <= 0 ? DEFAULT_NEAR : near;
        this.far = far <= this.near ? DEFAULT_FAR : far;
        this.isMain = isMain;
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    public Projection projection() {
        return projection;
    }

    public float fovDegrees() {
        return fovDegrees;
    }

    public float orthoHalfHeight() {
        return orthoHalfHeight;
    }

    /** Always greater than 0 (clamped in the constructor). */
    public float near() {
        return near;
    }

    /** Always greater than {@link #near()}. */
    public float far() {
        return far;
    }

    public boolean isMain() {
        return isMain;
    }

    /** The mode this camera serves (Chapter 15 §15.2). */
    public CameraMode mode() {
        return mode;
    }

    /**
     * The projection matrix for this camera at the given aspect
     * ratio (width / height). The aspect comes from the
     * framebuffer, never from the window size — on a high-DPI
     * display the two differ (Chapter 03 §3.2.1).
     */
    public Mat4 projectionMatrix(float aspect) {
        return switch (projection) {
            case PERSPECTIVE -> Mat4.perspective(fovDegrees, aspect, near, far);
            case ORTHOGRAPHIC -> Mat4.orthographic(orthoHalfHeight, aspect, near, far);
        };
    }

    /**
     * The view matrix for a camera at {@code position} looking at
     * {@code target}, with {@code up} as the up direction.
     */
    public Mat4 viewMatrix(Vec3 position, Vec3 target, Vec3 up) {
        return Mat4.lookAt(position, target, up);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Camera camera
                && projection == camera.projection
                && Float.compare(fovDegrees, camera.fovDegrees) == 0
                && Float.compare(orthoHalfHeight, camera.orthoHalfHeight) == 0
                && Float.compare(near, camera.near) == 0
                && Float.compare(far, camera.far) == 0
                && isMain == camera.isMain
                && mode == camera.mode;
    }

    @Override
    public int hashCode() {
        return Objects.hash(projection, fovDegrees, orthoHalfHeight, near, far, isMain, mode);
    }

    @Override
    public String toString() {
        return "Camera{projection=" + projection + ", fovDegrees=" + fovDegrees
                + ", orthoHalfHeight=" + orthoHalfHeight + ", near=" + near
                + ", far=" + far + ", isMain=" + isMain + ", mode=" + mode + "}";
    }
}

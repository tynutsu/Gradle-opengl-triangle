package editor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import scene.Camera;
import scene.CameraSystem;
import scene.Mat4;
import scene.Vec3;
import ui.minimal.UiRect;

/**
 * The editor camera (Chapter 04 §4.3): independent of any game
 * camera, SketchUp-style. Orbit with middle-mouse drag (or Alt +
 * left-drag), pan with Shift + middle-drag (or right-drag), zoom
 * with the mouse wheel - dolly toward the cursor point, not the
 * screen centre. WASD + QE flies while the right mouse button is
 * held (Phase 3 stand-in: the fly camera reads GLFW input
 * directly; action maps arrive in Phase 5). F focuses the
 * selection, Home resets to the default view. Speed is adjustable
 * 0.1×–10×, with {@code [} / {@code ]} as shortcuts.
 *
 * <p>Pure logic over {@link InputSnapshot}: no GLFW, no GL, fully
 * unit-testable. The camera state is saved per scene in the
 * scene file's {@code "editor": {"camera": {...}}} sidecar,
 * which the game loader ignores - editor state never affects
 * gameplay.
 */
public final class EditorCamera {

    /** Orbit speed: radians of yaw/pitch per pixel dragged. */
    public static final float ORBIT_RADIANS_PER_PIXEL = 0.005f;
    /** Fly speed in metres per second at speed 1×. */
    public static final float FLY_METRES_PER_SECOND = 3.0f;
    /** Minimum and maximum fly speed multiplier. */
    public static final float MIN_SPEED = 0.1f;
    public static final float MAX_SPEED = 10.0f;
    /** Zoom per wheel notch: the distance multiplies by this. */
    public static final float ZOOM_PER_NOTCH = 0.9f;
    /** Field of view of the editor's perspective camera. */
    public static final float FOV_DEGREES = 60.0f;

    private static final float MIN_PITCH_DEGREES = -89.0f;
    private static final float MAX_PITCH_DEGREES = 89.0f;
    private static final float MIN_DISTANCE = 0.1f;
    private static final float MAX_DISTANCE = 500.0f;

    private Vec3 target;
    private float yawDegrees;
    private float pitchDegrees;
    private float distance;
    private float speed;
    private boolean orthographic;
    private float orthoHalfHeight;
    private float previousMouseX;
    private float previousMouseY;
    private boolean havePreviousMouse;

    /** The default view: the plan's default camera position, looking at the origin. */
    public EditorCamera() {
        this.target = Camera.DEFAULT_TARGET;
        Vec3 offset = Camera.DEFAULT_POSITION.subtract(Camera.DEFAULT_TARGET);
        this.distance = (float) Math.sqrt(offset.dot(offset));
        Vec3 forward = Camera.DEFAULT_TARGET.subtract(Camera.DEFAULT_POSITION).normalised();
        this.yawDegrees = (float) Math.toDegrees(Math.atan2(forward.x(), -forward.z()));
        this.pitchDegrees = (float) Math.toDegrees(Math.asin(clamp(forward.y(), -1, 1)));
        this.speed = 1.0f;
        this.orthographic = false;
        this.orthoHalfHeight = Camera.DEFAULT_ORTHO_HALF_HEIGHT;
    }

    /** The camera position, derived from target, yaw, pitch and distance. */
    public Vec3 position() {
        Vec3 forward = forward();
        return target.subtract(forward.multiply(distance));
    }

    /** The point the camera orbits around. */
    public Vec3 target() {
        return target;
    }

    /** Yaw in degrees: 0 looks down -Z, positive turns left. */
    public float yawDegrees() {
        return yawDegrees;
    }

    /** Pitch in degrees: positive looks up. */
    public float pitchDegrees() {
        return pitchDegrees;
    }

    /** Orbit distance in metres. */
    public float distance() {
        return distance;
    }

    /** Fly speed multiplier, 0.1–10. */
    public float speed() {
        return speed;
    }

    /** True when the viewport is orthographic (top/front/side on demand). */
    public boolean orthographic() {
        return orthographic;
    }

    /** Orthographic half-height in metres. */
    public float orthoHalfHeight() {
        return orthoHalfHeight;
    }

    /** Sets the fly speed multiplier, clamped to 0.1–10. */
    public void setSpeed(float speed) {
        this.speed = Math.min(MAX_SPEED, Math.max(MIN_SPEED, speed));
    }

    /** Switches between perspective and orthographic. */
    public void setOrthographic(boolean orthographic) {
        this.orthographic = orthographic;
    }

    /**
     * Applies one frame of input. Mouse gestures only count
     * inside {@code viewport} - a drag that starts on a panel
     * must never orbit the camera. {@code dtSeconds} is the
     * frame time, for the fly movement.
     */
    public void update(InputSnapshot input, float dtSeconds, UiRect viewport) {
        boolean inViewport = viewport.contains(input.mouseX(), input.mouseY());
        float dx = havePreviousMouse ? input.mouseX() - previousMouseX : 0;
        float dy = havePreviousMouse ? input.mouseY() - previousMouseY : 0;
        previousMouseX = input.mouseX();
        previousMouseY = input.mouseY();
        havePreviousMouse = true;

        if (inViewport && input.middleDown() && (input.shiftDown() || input.altDown())) {
            pan(dx, dy);
        } else if (inViewport && input.rightDown() && input.shiftDown()) {
            pan(dx, dy);
        } else if (inViewport && input.middleDown()) {
            orbit(dx, dy);
        } else if (inViewport && input.altDown() && input.leftDown()) {
            orbit(dx, dy);
        } else if (inViewport && input.rightDown()) {
            pan(dx, dy);
        }

        if (inViewport && input.scrollY() != 0) {
            zoom(input.scrollY(), input.mouseX(), input.mouseY(), viewport);
        }

        if (input.keysPressed().contains("LEFT_BRACKET")) {
            setSpeed(speed / 1.25f);
        }
        if (input.keysPressed().contains("RIGHT_BRACKET")) {
            setSpeed(speed * 1.25f);
        }
        if (inViewport && input.rightDown()) {
            fly(input, dtSeconds);
        }
        if (input.keysPressed().contains("HOME")) {
            reset();
        }
    }

    /** Orbits by the given pixel drag: right drags turn the view right. */
    public void orbit(float dxPixels, float dyPixels) {
        yawDegrees -= (float) Math.toDegrees(dxPixels * ORBIT_RADIANS_PER_PIXEL);
        pitchDegrees = Math.min(MAX_PITCH_DEGREES,
                Math.max(MIN_PITCH_DEGREES,
                        pitchDegrees + (float) Math.toDegrees(dyPixels * ORBIT_RADIANS_PER_PIXEL)));
    }

    /** Pans the orbit target across the view plane by the given pixel drag. */
    public void pan(float dxPixels, float dyPixels) {
        float scale = distance * 0.0016f;
        Vec3 right = right();
        Vec3 up = up();
        target = target.subtract(right.multiply(dxPixels * scale))
                .add(up.multiply(dyPixels * scale));
    }

    /**
     * Zooms by wheel notches (positive scroll zooms in), toward
     * the point under the cursor: the orbit target slides toward
     * the cursor's ray as the distance shrinks, so zooming
     * toward the cursor is what actually happens (Chapter 04
     * §4.3 - zooming toward the centre is the most complained-
     * about editor bug in existence).
     */
    public void zoom(float notches, float mouseX, float mouseY, UiRect viewport) {
        // Orthographic zoom (changing the half-height) is not
        // implemented yet: in an orthographic view moving the
        // camera along its axis changes nothing, so the wheel is
        // a no-op there rather than a confusing pan.
        if (orthographic) {
            return;
        }
        float factor = (float) Math.pow(ZOOM_PER_NOTCH, notches);
        float newDistance = Math.min(MAX_DISTANCE, Math.max(MIN_DISTANCE, distance * factor));
        if (newDistance == distance) {
            return;
        }
        Vec3 cursorPoint = pointAtDistance(mouseX, mouseY, viewport, distance);
        float keep = newDistance / distance;
        target = cursorPoint.multiply(1 - keep).add(target.multiply(keep));
        distance = newDistance;
    }

    /** Frames the given centre/radius: F focuses the selection. */
    public void focus(Vec3 centre, float radius) {
        if (centre == null || radius <= 0) {
            throw new IllegalArgumentException("Focus needs a centre and a positive radius");
        }
        target = centre;
        float halfFov = (float) Math.toRadians(FOV_DEGREES / 2);
        distance = Math.min(MAX_DISTANCE, Math.max(MIN_DISTANCE, radius / (float) Math.tan(halfFov) * 1.2f));
    }

    /** Resets to the default view. */
    public void reset() {
        EditorCamera fresh = new EditorCamera();
        target = fresh.target;
        yawDegrees = fresh.yawDegrees;
        pitchDegrees = fresh.pitchDegrees;
        distance = fresh.distance;
        speed = fresh.speed;
        orthographic = fresh.orthographic;
        orthoHalfHeight = fresh.orthoHalfHeight;
    }

    /** The resolved camera for this frame, at the given aspect ratio. */
    public CameraSystem.ResolvedCamera resolvedCamera(float aspect) {
        Camera camera = orthographic
                ? new Camera(Camera.Projection.ORTHOGRAPHIC, FOV_DEGREES, orthoHalfHeight,
                        Camera.DEFAULT_NEAR, Camera.DEFAULT_FAR, false)
                : new Camera(Camera.Projection.PERSPECTIVE, FOV_DEGREES, orthoHalfHeight,
                        Camera.DEFAULT_NEAR, Camera.DEFAULT_FAR, false);
        Vec3 position = position();
        Mat4 view = Mat4.lookAt(position, target, new Vec3(0, 1, 0));
        return new CameraSystem.ResolvedCamera(camera, view, camera.projectionMatrix(aspect));
    }

    /** The forward direction (target − position), normalised. */
    public Vec3 forward() {
        float yaw = (float) Math.toRadians(yawDegrees);
        float pitch = (float) Math.toRadians(pitchDegrees);
        return new Vec3(
                (float) (Math.sin(yaw) * Math.cos(pitch)),
                (float) Math.sin(pitch),
                (float) (-Math.cos(yaw) * Math.cos(pitch))).normalised();
    }

    /** The right direction, normalised. */
    public Vec3 right() {
        return forward().cross(new Vec3(0, 1, 0)).normalised();
    }

    /** The up direction, normalised. */
    public Vec3 up() {
        return right().cross(forward()).normalised();
    }

    /**
     * The point on the cursor's ray at the given distance from
     * the camera - the zoom target. Perspective only; the
     * orthographic view does not zoom (see {@link #zoom}).
     */
    Vec3 pointAtDistance(float mouseX, float mouseY, UiRect viewport, float distanceAlongRay) {
        float ndcX = 2 * (mouseX - viewport.x()) / viewport.width() - 1;
        float ndcY = 1 - 2 * (mouseY - viewport.y()) / viewport.height();
        float halfFov = (float) Math.toRadians(FOV_DEGREES / 2);
        float aspect = viewport.width() / viewport.height();
        Vec3 direction = forward()
                .add(right().multiply(ndcX * (float) Math.tan(halfFov) * aspect))
                .add(up().multiply(ndcY * (float) Math.tan(halfFov)))
                .normalised();
        return position().add(direction.multiply(distanceAlongRay));
    }

    private void fly(InputSnapshot input, float dtSeconds) {
        Vec3 move = Vec3.ZERO;
        Vec3 forward = forward();
        Vec3 right = right();
        if (input.keysDown().contains("W")) {
            move = move.add(forward);
        }
        if (input.keysDown().contains("S")) {
            move = move.subtract(forward);
        }
        if (input.keysDown().contains("D")) {
            move = move.add(right);
        }
        if (input.keysDown().contains("A")) {
            move = move.subtract(right);
        }
        if (input.keysDown().contains("E")) {
            move = move.add(new Vec3(0, 1, 0));
        }
        if (input.keysDown().contains("Q")) {
            move = move.subtract(new Vec3(0, 1, 0));
        }
        if (move.x() == 0 && move.y() == 0 && move.z() == 0) {
            return;
        }
        Vec3 delta = move.normalised().multiply(FLY_METRES_PER_SECOND * speed * dtSeconds);
        target = target.add(delta);
    }

    /** Serialises the camera into the scene's editor sidecar. */
    public ObjectNode toJson(ObjectMapper mapper) {
        ObjectNode camera = mapper.createObjectNode();
        camera.set("position", vec3(mapper, position()));
        camera.set("target", vec3(mapper, target));
        camera.put("yawDegrees", yawDegrees);
        camera.put("pitchDegrees", pitchDegrees);
        camera.put("distance", distance);
        camera.put("speed", speed);
        camera.put("orthographic", orthographic);
        camera.put("orthoHalfHeight", orthoHalfHeight);
        ObjectNode editor = mapper.createObjectNode();
        editor.set("camera", camera);
        return editor;
    }

    /** Restores the camera from an editor sidecar, or leaves the default when absent. */
    public void fromJson(JsonNode editorBlock) {
        if (editorBlock == null || !editorBlock.has("camera")) {
            return;
        }
        JsonNode camera = editorBlock.get("camera");
        if (camera.has("target")) {
            target = readVec3(camera.get("target"), target);
        }
        if (camera.has("yawDegrees")) {
            yawDegrees = (float) camera.get("yawDegrees").asDouble(yawDegrees);
        }
        if (camera.has("pitchDegrees")) {
            pitchDegrees = (float) camera.get("pitchDegrees").asDouble(pitchDegrees);
            pitchDegrees = Math.min(MAX_PITCH_DEGREES, Math.max(MIN_PITCH_DEGREES, pitchDegrees));
        }
        if (camera.has("distance")) {
            distance = Math.min(MAX_DISTANCE,
                    Math.max(MIN_DISTANCE, (float) camera.get("distance").asDouble(distance)));
        }
        if (camera.has("speed")) {
            setSpeed((float) camera.get("speed").asDouble(speed));
        }
        if (camera.has("orthographic")) {
            orthographic = camera.get("orthographic").asBoolean(orthographic);
        }
        if (camera.has("orthoHalfHeight")) {
            orthoHalfHeight = (float) camera.get("orthoHalfHeight").asDouble(orthoHalfHeight);
        }
        if (camera.has("position")) {
            // The position is derived, not stored: a stored
            // position that disagrees with target/yaw/pitch/
            // distance is ignored, so a hand-edited sidecar
            // cannot put the camera in an inconsistent state.
        }
    }

    private static ArrayNode vec3(ObjectMapper mapper, Vec3 value) {
        ArrayNode node = mapper.createArrayNode();
        node.add(value.x());
        node.add(value.y());
        node.add(value.z());
        return node;
    }

    private static Vec3 readVec3(JsonNode node, Vec3 fallback) {
        if (!node.isArray() || node.size() != 3) {
            return fallback;
        }
        return new Vec3((float) node.get(0).asDouble(fallback.x()),
                (float) node.get(1).asDouble(fallback.y()),
                (float) node.get(2).asDouble(fallback.z()));
    }

    private static float clamp(float value, float min, float max) {
        return Math.min(max, Math.max(min, value));
    }
}

package editor;

import java.util.LinkedHashMap;
import java.util.Map;

import scene.CameraSystem;
import scene.Entity;
import scene.Mat4;
import scene.Transform;
import scene.Vec3;
import ui.minimal.UiRect;

/**
 * The editor gizmo (Chapter 04 §4.3): translate (arrows), rotate
 * (rings) and scale (handles), toggled with W / E / R, exactly as
 * in Unreal/Unity, so muscle memory transfers. Axes are world
 * axes — X red, Y green (up), Z blue. Dragging an axis constrains
 * movement to that axis; dragging the centre square of the
 * translate gizmo moves in the camera plane. Snapping: hold Ctrl
 * for grid snap (default 0.5 m, steps 0.1 / 0.25 / 0.5 / 1.0 m),
 * hold Ctrl while rotating for 15° snap, hold Ctrl while scaling
 * for 0.1 steps. Snap settings live in the toolbar, visible at
 * all times.
 *
 * <p>Pure math over rays and transforms — no GL, no widgets — so
 * the ray-axis test, the snap rounding and the drag deltas are
 * all unit-testable. A drag is a session ({@link Drag}): it
 * accumulates deltas from the transforms it started with and
 * returns fresh transforms on every update, so the caller commits
 * one {@link MoveEntitiesCommand} on release, not one per frame.
 */
public final class Gizmo {

    /** What the gizmo does: translate, rotate, scale. */
    public enum Mode {
        TRANSLATE, ROTATE, SCALE
    }

    /** Which part of the gizmo the cursor is on. */
    public enum Axis {
        X, Y, Z, CENTRE, NONE
    }

    /** The snap steps the toolbar cycles through, in metres. */
    public static final float[] SNAP_STEPS_METRES = {0.1f, 0.25f, 0.5f, 1.0f};

    /** The default grid snap, in metres. */
    public static final float DEFAULT_SNAP_METRES = 0.5f;

    /** The rotation snap, in degrees. */
    public static final float ROTATE_SNAP_DEGREES = 15.0f;

    /** The scale snap step (a factor, e.g. 1.0 → 1.1 → 1.2). */
    public static final float SCALE_SNAP_STEP = 0.1f;

    /** Axis colours: X red, Y green (up), Z blue (Chapter 04 §4.3). */
    public static final int AXIS_X_COLOUR = 0xFFE5484D;
    /** Axis colours: X red, Y green (up), Z blue (Chapter 04 §4.3). */
    public static final int AXIS_Y_COLOUR = 0xFF4CAF50;
    /** Axis colours: X red, Y green (up), Z blue (Chapter 04 §4.3). */
    public static final int AXIS_Z_COLOUR = 0xFF2196F3;
    /** Hover highlight: the axis under the cursor draws brighter, with a tooltip naming it. */
    public static final int AXIS_HOVER_COLOUR = 0xFFFFEB3B;

    private Gizmo() {
    }

    /** The world direction of an axis. */
    public static Vec3 axisDirection(Axis axis) {
        return switch (axis) {
            case X -> new Vec3(1, 0, 0);
            case Y -> new Vec3(0, 1, 0);
            case Z -> new Vec3(0, 0, 1);
            case CENTRE, NONE -> Vec3.ZERO;
        };
    }

    /** The colour an axis draws in. */
    public static int axisColour(Axis axis) {
        return switch (axis) {
            case X -> AXIS_X_COLOUR;
            case Y -> AXIS_Y_COLOUR;
            case Z -> AXIS_Z_COLOUR;
            case CENTRE, NONE -> 0xFFFFFFFF;
        };
    }

    /** Rounds a value to the nearest multiple of {@code step} (0.5 m, 15°, 0.1, …). */
    public static float snap(float value, float step) {
        if (step <= 0) {
            return value;
        }
        return Math.round(value / step) * step;
    }

    /**
     * The gizmo's axis length in metres: a fixed fraction of the
     * camera distance, so the gizmo stays about the same size on
     * screen as the camera moves.
     */
    public static float axisLength(EditorCamera camera) {
        return camera.distance() * 0.18f;
    }

    /** How close, in metres, the cursor's ray must pass to an axis to hover it. */
    public static float hoverTolerance(EditorCamera camera) {
        return Math.max(0.05f, camera.distance() * 0.035f);
    }

    /**
     * Which part of the gizmo the ray is on: the closest axis
     * within tolerance, the centre square when the ray passes
     * very close to the origin, or {@link Axis#NONE}. The centre
     * wins over an axis — the square sits where the axes meet.
     */
    public static Axis hoveredAxis(EditorPicker.Ray ray, Vec3 origin, EditorCamera camera) {
        float tolerance = hoverTolerance(camera);
        float length = axisLength(camera);
        Float centreDistance = rayPointDistance(ray, origin);
        if (centreDistance != null && centreDistance < tolerance * 1.5f) {
            return Axis.CENTRE;
        }
        Axis best = Axis.NONE;
        float bestDistance = tolerance;
        for (Axis axis : new Axis[]{Axis.X, Axis.Y, Axis.Z}) {
            RayAxis closest = closestRayAxis(ray, origin, axisDirection(axis), length);
            if (closest != null && closest.t() >= 0 && closest.t() <= length
                    && closest.distance() < bestDistance) {
                bestDistance = closest.distance();
                best = axis;
            }
        }
        return best;
    }

    /**
     * Projects a world point to window pixels (y-down) inside the
     * viewport, or null when the point is behind the camera. Used
     * to draw the gizmo's axes as screen-space lines.
     */
    public static float[] project(Vec3 world, EditorCamera camera, UiRect viewport) {
        float aspect = viewport.width() / Math.max(1, viewport.height());
        CameraSystem.ResolvedCamera resolved = camera.resolvedCamera(aspect);
        Mat4 clipMatrix = resolved.projection().multiply(resolved.view());
        float[] clip = clipMatrix.transformClip(world);
        if (clip[3] <= 0) {
            return null;
        }
        float ndcX = clip[0] / clip[3];
        float ndcY = clip[1] / clip[3];
        return new float[]{
                viewport.x() + (ndcX + 1) / 2 * viewport.width(),
                viewport.y() + (1 - ndcY) / 2 * viewport.height()};
    }

    /** Starts a drag on an axis (or the centre) from the current ray. */
    public static Drag begin(Mode mode, Axis axis, EditorPicker.Ray ray, Vec3 origin,
                             EditorCamera camera, Map<Entity, Transform> startTransforms) {
        return new Drag(mode, axis, ray, origin, camera, startTransforms);
    }

    /** One gizmo drag: deltas accumulate from the starting transforms, never from the last frame. */
    public static final class Drag {

        private final Mode mode;
        private final Axis axis;
        private final Vec3 origin;
        private final Map<Entity, Transform> start;
        private final Vec3 axisDir;
        private final Vec3 planeNormal;
        private final float startT;
        private final Vec3 startPoint;
        private final float startAngle;
        private final float startRayT;

        private Drag(Mode mode, Axis axis, EditorPicker.Ray ray, Vec3 origin,
                     EditorCamera camera, Map<Entity, Transform> startTransforms) {
            this.mode = mode;
            this.axis = axis;
            this.origin = origin;
            this.start = copyAll(startTransforms);
            this.axisDir = axisDirection(axis);
            Vec3 viewDir = camera.forward();
            if (mode == Mode.ROTATE) {
                // The rotation plane is perpendicular to the axis, through the origin.
                this.planeNormal = axisDir;
                Float t = rayPlane(ray, origin, axisDir);
                Vec3 hit = t == null ? origin : rayPoint(ray, t);
                this.startPoint = hit;
                this.startAngle = angleAround(hit, origin, axisDir);
                this.startT = 0;
                this.startRayT = t == null ? 0 : t;
            } else if (axis == Axis.CENTRE) {
                // The camera plane through the origin.
                this.planeNormal = viewDir;
                Float t = rayPlane(ray, origin, viewDir);
                this.startPoint = t == null ? origin : rayPoint(ray, t);
                this.startAngle = 0;
                this.startT = 0;
                this.startRayT = t == null ? 0 : t;
            } else {
                // The plane that contains the axis and faces the
                // camera: its normal is the view direction with
                // the axis component removed. When the axis points
                // almost at the camera, that degenerates, so the
                // camera plane is the fallback.
                Vec3 normal = viewDir.subtract(axisDir.multiply(viewDir.dot(axisDir)));
                if (normal.dot(normal) < 1e-6f) {
                    normal = viewDir;
                }
                this.planeNormal = normal.normalised();
                Float t = rayPlane(ray, origin, planeNormal);
                Vec3 hit = t == null ? origin : rayPoint(ray, t);
                this.startPoint = hit;
                this.startT = hit.subtract(origin).dot(axisDir);
                this.startAngle = 0;
                this.startRayT = t == null ? 0 : t;
            }
        }

        /** The gizmo mode this drag is in. */
        public Mode mode() {
            return mode;
        }

        /** The axis this drag is on. */
        public Axis axis() {
            return axis;
        }

        /** The transforms the drag started from (copies). */
        public Map<Entity, Transform> startTransforms() {
            return copyAll(start);
        }

        /**
         * The transforms after applying this drag's delta for the
         * given ray — computed from the starting transforms every
         * time, so a drag never drifts. Returns the starting
         * transforms unchanged when the ray misses the drag plane.
         */
        public Map<Entity, Transform> update(EditorPicker.Ray ray, boolean snap, float snapStep) {
            return switch (mode) {
                case TRANSLATE -> updateTranslate(ray, snap, snapStep);
                case ROTATE -> updateRotate(ray, snap);
                case SCALE -> updateScale(ray, snap);
            };
        }

        private Map<Entity, Transform> updateTranslate(EditorPicker.Ray ray, boolean snap, float snapStep) {
            Float t = rayPlane(ray, origin, planeNormal);
            if (t == null) {
                return copyAll(start);
            }
            Vec3 hit = rayPoint(ray, t);
            Vec3 delta;
            if (axis == Axis.CENTRE) {
                delta = hit.subtract(startPoint);
                if (snap) {
                    delta = new Vec3(snap(delta.x(), snapStep), snap(delta.y(), snapStep),
                            snap(delta.z(), snapStep));
                }
            } else {
                float along = hit.subtract(origin).dot(axisDir) - startT;
                if (snap) {
                    along = snap(along, snapStep);
                }
                delta = axisDir.multiply(along);
            }
            Map<Entity, Transform> result = new LinkedHashMap<>();
            for (Map.Entry<Entity, Transform> entry : start.entrySet()) {
                Transform before = entry.getValue();
                result.put(entry.getKey(), new Transform(before.position().add(delta),
                        before.rotationEulerDegrees(), before.scale()));
            }
            return result;
        }

        private Map<Entity, Transform> updateRotate(EditorPicker.Ray ray, boolean snap) {
            Float t = rayPlane(ray, origin, planeNormal);
            if (t == null) {
                return copyAll(start);
            }
            Vec3 hit = rayPoint(ray, t);
            float angle = angleAround(hit, origin, axisDir) - startAngle;
            if (snap) {
                angle = snap(angle, ROTATE_SNAP_DEGREES);
            }
            Mat4 rotation = Mat4.rotationAxis(axisDir, angle);
            Map<Entity, Transform> result = new LinkedHashMap<>();
            for (Map.Entry<Entity, Transform> entry : start.entrySet()) {
                Transform before = entry.getValue();
                Vec3 position = origin.add(rotation.transformPoint(
                        before.position().subtract(origin)));
                Mat4 rotated = rotation.multiply(Mat4.rotationYXZ(before.rotationEulerDegrees()));
                result.put(entry.getKey(), new Transform(position, rotated.toEulerYXZ(), before.scale()));
            }
            return result;
        }

        private Map<Entity, Transform> updateScale(EditorPicker.Ray ray, boolean snap) {
            Float t = rayPlane(ray, origin, planeNormal);
            if (t == null) {
                return copyAll(start);
            }
            float factor;
            if (axis == Axis.CENTRE) {
                factor = startRayT <= 0 ? 1 : t / startRayT;
            } else {
                Vec3 hit = rayPoint(ray, t);
                float along = hit.subtract(origin).dot(axisDir);
                factor = Math.abs(startT) < 1e-6f ? 1 : along / startT;
            }
            if (snap) {
                factor = snap(factor, SCALE_SNAP_STEP);
            }
            factor = Math.max(0.1f, factor);
            Map<Entity, Transform> result = new LinkedHashMap<>();
            for (Map.Entry<Entity, Transform> entry : start.entrySet()) {
                Transform before = entry.getValue();
                Vec3 scale = before.scale();
                Vec3 next = axis == Axis.CENTRE
                        ? new Vec3(scale.x() * factor, scale.y() * factor, scale.z() * factor)
                        : scaleForAxis(scale, factor);
                result.put(entry.getKey(), new Transform(before.position(),
                        before.rotationEulerDegrees(), next));
            }
            return result;
        }

        private Vec3 scaleForAxis(Vec3 scale, float factor) {
            return switch (axis) {
                case X -> new Vec3(scale.x() * factor, scale.y(), scale.z());
                case Y -> new Vec3(scale.x(), scale.y() * factor, scale.z());
                case Z -> new Vec3(scale.x(), scale.y(), scale.z() * factor);
                case CENTRE, NONE -> scale;
            };
        }

        private static Map<Entity, Transform> copyAll(Map<Entity, Transform> transforms) {
            Map<Entity, Transform> copies = new LinkedHashMap<>();
            for (Map.Entry<Entity, Transform> entry : transforms.entrySet()) {
                copies.put(entry.getKey(), ComponentCopy.copyTransform(entry.getValue()));
            }
            return copies;
        }
    }

    /** The ray parameter where the ray meets the plane, or null when it never does. */
    static Float rayPlane(EditorPicker.Ray ray, Vec3 point, Vec3 normal) {
        float denom = ray.direction().dot(normal);
        if (Math.abs(denom) < 1e-6f) {
            return null;
        }
        float t = point.subtract(ray.origin()).dot(normal) / denom;
        return t < 0 ? null : t;
    }

    /** The point on the ray at parameter {@code t}. */
    static Vec3 rayPoint(EditorPicker.Ray ray, float t) {
        return ray.origin().add(ray.direction().multiply(t));
    }

    /** The distance from the ray to a point, or null when the point is behind the ray. */
    static Float rayPointDistance(EditorPicker.Ray ray, Vec3 point) {
        float t = point.subtract(ray.origin()).dot(ray.direction());
        if (t < 0) {
            return (float) Math.sqrt(point.subtract(ray.origin()).dot(point.subtract(ray.origin())));
        }
        Vec3 closest = rayPoint(ray, t);
        Vec3 diff = point.subtract(closest);
        return (float) Math.sqrt(diff.dot(diff));
    }

    /** The closest approach of the ray to an axis segment: the distance and the parameter along it. */
    private record RayAxis(float distance, float t) {
    }

    static RayAxis closestRayAxis(EditorPicker.Ray ray, Vec3 origin, Vec3 axisDir, float length) {
        Vec3 w = ray.origin().subtract(origin);
        Vec3 d = ray.direction();
        float b = d.dot(axisDir);
        float dDotW = d.dot(w);
        float uDotW = axisDir.dot(w);
        float denom = 1 - b * b;
        float t;
        float s;
        if (Math.abs(denom) < 1e-6f) {
            t = Math.max(0, Math.min(length, uDotW));
            s = b * t - dDotW;
        } else {
            t = (uDotW - b * dDotW) / denom;
            if (t < 0) {
                t = 0;
            } else if (t > length) {
                t = length;
            }
            s = b * t - dDotW;
        }
        if (s < 0) {
            s = 0;
            t = Math.max(0, Math.min(length, uDotW));
        }
        Vec3 diff = w.add(d.multiply(s)).subtract(axisDir.multiply(t));
        return new RayAxis((float) Math.sqrt(diff.dot(diff)), t);
    }

    /** The angle of a point around an axis, in degrees, in a fixed basis perpendicular to the axis. */
    static float angleAround(Vec3 point, Vec3 origin, Vec3 axis) {
        Vec3 ref = Math.abs(axis.y()) < 0.9f ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = axis.cross(ref).normalised();
        Vec3 v = axis.cross(u);
        Vec3 diff = point.subtract(origin);
        return (float) Math.toDegrees(Math.atan2(diff.dot(v), diff.dot(u)));
    }
}

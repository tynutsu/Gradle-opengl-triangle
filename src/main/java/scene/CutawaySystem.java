package scene;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The cutaway tools (Chapter 15 §15.6): the answer to the
 * isometric room problem — an isometric camera looking at a
 * roofed room sees the roof, not the room. Three tools, all
 * camera-side, all by material opacity (never a shader hack):
 *
 * <ul>
 *   <li>(a) Cutaway / hide-roof: an entity tagged
 *       {@link Tags#ROOF} is hidden when the camera is
 *       isometric or top-down and the roof is between the
 *       camera and the focus — a raycast from the camera to
 *       the focus, faded out over {@link #FADE_SECONDS}.</li>
 *   <li>(b) Wall fading: a mesh entity between the camera and
 *       the player fades to {@link #WALL_FADE_OPACITY} so the
 *       player stays visible, with a {@link #HYSTERESIS_METRES}
 *       hysteresis so walls do not flicker at the boundary.</li>
 *   <li>(c) X-ray: in the editor, a "Show interior" toggle
 *       hides all roofs at once (no raycast needed) and keeps
 *       the wall fading — the cutaway rules then apply
 *       whatever the camera mode is.</li>
 * </ul>
 *
 * <p>The occluder test is the mesh entity's world unit cube
 * (the same approximation as the third-person wall pull-in):
 * the exact mesh bounds live in the renderer's mesh cache,
 * and the physics raycast of Chapter 09 replaces it. The
 * player drive entity carries no mesh, so it can never fade
 * itself; a small prop between the camera and the player
 * fades like a wall, because the rule is "occludes the
 * player", not "is tagged wall" — a WALL tag can narrow it
 * later if a level wants props to stay solid.</p>
 *
 * <p>This class is pure logic and holds no GL state: the
 * director (game) and the editor each own one instance,
 * update it once per frame, and the renderer reads the
 * current opacity per entity. The fade is per entity and
 * moves toward its target over {@link #FADE_SECONDS}, so a
 * roof that stops occluding fades back in instead of
 * popping.</p>
 */
public final class CutawaySystem {

    /** The opacity of a faded wall: 30% (Chapter 15 §15.6). */
    public static final float WALL_FADE_OPACITY = 0.3f;
    /** The opacity of a hidden roof: 0, fully faded out (Chapter 15 §15.6). */
    public static final float ROOF_FADE_OPACITY = 0.0f;
    /** How long a fade takes, in seconds (Chapter 15 §15.6: 0.3 s). */
    public static final float FADE_SECONDS = 0.3f;
    /** The hysteresis on the wall fade-out, in metres (Chapter 15 §15.6: 0.5 m). */
    public static final float HYSTERESIS_METRES = 0.5f;

    private boolean xray;
    private final Map<Entity, Float> current = new HashMap<>();
    private final Map<Entity, Boolean> faded = new HashMap<>();

    /** The X-ray toggle (Chapter 15 §15.6c): hides all roofs at once. */
    public boolean isXray() {
        return xray;
    }

    /** Sets the X-ray toggle. */
    public void setXray(boolean xray) {
        this.xray = xray;
    }

    /**
     * The current opacity for an entity: 1 when fully visible,
     * {@link #WALL_FADE_OPACITY} for a faded wall,
     * {@link #ROOF_FADE_OPACITY} for a hidden roof, and between
     * the two while a fade is running. An entity this system
     * has never seen is fully visible.
     */
    public float opacityFor(Entity entity) {
        return current.getOrDefault(entity, 1.0f);
    }

    /**
     * One frame: recomputes the fade target for every visible
     * mesh entity and moves the current opacity toward it.
     * {@code active} is true when the cutaway applies at all —
     * the game passes true in isometric/top-down, the editor
     * passes the X-ray toggle. When inactive, every target is
     * fully visible and the opacities fade back.
     * <p>Callers must run the {@link TransformSystem} before
     * this, or the world matrices are stale (Main does, every
     * frame — one frame behind the director's update for an
     * entity that moved; roofs and walls are static, so it
     * does not matter there). The same contract as the
     * third-person wall pull-in.</p>
     *
     * @param cameraPosition where the camera is
     * @param focus the ground point the camera looks at (the
     *        roof raycast runs camera to focus)
     * @param occludeTarget the point the wall raycast runs to
     *        (the player's eye in the game, the editor camera's
     *        target in the editor)
     */
    public void update(Scene scene, Vec3 cameraPosition, Vec3 focus, Vec3 occludeTarget,
                       boolean active, float dtSeconds) {
        Objects.requireNonNull(scene, "scene");
        Objects.requireNonNull(cameraPosition, "cameraPosition");
        Objects.requireNonNull(focus, "focus");
        Objects.requireNonNull(occludeTarget, "occludeTarget");
        float step = dtSeconds <= 0 ? 0 : dtSeconds / FADE_SECONDS;
        Set<Entity> seen = new HashSet<>();
        for (Entity entity : scene.entitiesWith(MeshRenderer.class, Transform.class)) {
            MeshRenderer renderer = scene.getComponent(entity, MeshRenderer.class);
            if (renderer == null || !renderer.visible()) {
                continue;
            }
            Transform transform = scene.getComponent(entity, Transform.class);
            if (transform == null) {
                continue;
            }
            seen.add(entity);
            float target = targetOpacity(scene, entity, transform, cameraPosition, focus, occludeTarget, active);
            float next = moveToward(current.getOrDefault(entity, 1.0f), target, step);
            current.put(entity, next);
            if (Float.compare(next, 1.0f) == 0 && Float.compare(target, 1.0f) == 0) {
                faded.remove(entity);
            }
        }
        current.keySet().retainAll(seen);
        faded.keySet().retainAll(seen);
    }

    private float targetOpacity(Scene scene, Entity entity, Transform transform,
                                Vec3 cameraPosition, Vec3 focus, Vec3 occludeTarget, boolean active) {
        if (!active) {
            faded.remove(entity);
            return 1.0f;
        }
        Aabb box = Aabb.fromWorldUnitCube(transform.worldMatrix());
        Tags tags = scene.getComponent(entity, Tags.class);
        if (tags != null && tags.has(Tags.ROOF)) {
            // (a) Cutaway: a roof hides when it is between the
            // camera and the focus; X-ray hides every roof.
            if (xray) {
                return ROOF_FADE_OPACITY;
            }
            if (rayHitsBefore(cameraPosition, focus, box)) {
                return ROOF_FADE_OPACITY;
            }
            return 1.0f;
        }
        // (b) Wall fading: a mesh between the camera and the
        // player fades to 30%. The hysteresis keeps it faded
        // until the ray misses even the grown box, so a wall
        // on the boundary does not flicker.
        if (rayHitsBefore(cameraPosition, occludeTarget, box)) {
            faded.put(entity, true);
            return WALL_FADE_OPACITY;
        }
        if (Boolean.TRUE.equals(faded.get(entity))
                && rayHitsBefore(cameraPosition, occludeTarget, box.expand(HYSTERESIS_METRES))) {
            return WALL_FADE_OPACITY;
        }
        faded.remove(entity);
        return 1.0f;
    }

    /**
     * True when the ray from {@code from} to {@code to} hits
     * the box before reaching {@code to}. A degenerate ray
     * (from and to the same point) never hits: there is no
     * direction to test.
     */
    private static boolean rayHitsBefore(Vec3 from, Vec3 to, Aabb box) {
        Vec3 delta = to.subtract(from);
        if (delta.dot(delta) < 1e-12f) {
            return false;
        }
        Float hit = box.hitDistance(new Ray(from, delta));
        float distance = (float) Math.sqrt(delta.dot(delta));
        return hit != null && hit < distance;
    }

    private static float moveToward(float current, float target, float step) {
        if (current < target) {
            return Math.min(target, current + step);
        }
        return Math.max(target, current - step);
    }
}

package editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import audio.AudioBus;
import audio.AudioManager;
import audio.AudioSource;
import renderEngine.Srgb;
import scene.Camera;
import scene.CameraMode;
import scene.Entity;
import scene.IrradianceProbe;
import scene.Light;
import scene.MeshRenderer;
import scene.Name;
import scene.Parent;
import scene.Scene;
import scene.SpriteRenderer;
import scene.TextRenderer;
import scene.Transform;
import scene.Vec3;
import ui.UiContext;
import ui.UiRect;

/**
 * The details panel (Chapter 04 §4.4): for the selected entity,
 * one collapsible section per component, in a fixed order
 * (Transform first, then Name, then the rest alphabetically).
 * Each field is the right control for its type: {@code Vec3} is
 * three number fields with drag-to-change, colour is a swatch
 * plus three fields and a hex field, asset ids are a text field
 * plus a picker button, enums are dropdowns, booleans are
 * checkboxes. Every edit is a command — there is no code path
 * that changes the scene without going through undo.
 *
 * <p>Commit rules, so one undo entry means one edit: a scrub
 * (drag) applies live and commits one command on release, via
 * {@link UndoStack#pushApplied}; a typed value commits on Enter
 * (Escape or clicking away cancels it) via
 * {@link UndoStack#execute}. A non-number reverts to the previous
 * value with a status message; a zero scale is clamped to 0.0001
 * with a warning (Chapter 02 rule). A rename to a taken name is
 * refused with a status message — the scene de-duplicates names,
 * and a command must never silently rename to something else.
 *
 * <p>Multi-select shows "N entities selected" and edits the
 * Transform fields the selection shares; a field that differs
 * across the selection shows "—", never a misleading single
 * value. Moving the selection stays the gizmo's job (Chapter 04
 * §4.3): a drag moves every selected entity by the same delta.
 */
public final class DetailsPanel {

    private static final float ROW = UiContext.ROW_HEIGHT;
    private static final float STEP_POSITION = 0.1f;
    private static final float STEP_ROTATION = 0.5f;
    private static final float STEP_SCALE = 0.01f;
    private static final float STEP_COLOUR = 0.01f;

    private DetailsPanel() {
    }

    /** What a commit-on-Enter text field did this frame. */
    private record TextEdit(String value, boolean committed) {
    }

    /** A Vec3 field's live/commit behaviour, supplied by the caller. */
    private interface Vec3Edit {
        void applyLive(Vec3 value);

        /**
         * Commits one command for the edit. {@code alreadyApplied}
         * is true when the value was scrubbed live (drag) — the
         * command is already applied, so it is pushed, not
         * executed again; false when the value was typed, so the
         * command still has to run.
         */
        void commit(Vec3 before, Vec3 after, boolean alreadyApplied);
    }

    /** A scalar field's live/commit behaviour, supplied by the caller. */
    private interface ScalarEdit {
        void applyLive(float value);

        void commit(float before, float after, boolean alreadyApplied);
    }

    /** One collapsible component section: builds its fields starting at the given y. */
    private interface SectionFields {
        float build(float y);
    }

    /** Builds the details panel for the current selection into the panel's content rect. */
    public static void build(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                             EditorSelection selection, UiRect details) {
        // Chapter 08 (Issue 17): the details panel scrolls now.
        // ADR 0015's known limitation was that a long component
        // list cut off instead of spilling; the content is laid
        // out past the panel's bottom and the wheel scrolls it.
        UiRect content = ui.beginScrollPanel("details", "Details", details);
        Scene scene = state.scene;
        float y = content.y();
        if (selection.isEmpty()) {
            // An empty panel says what to do (2026-12-07 editor
            // UI review, finding 9): "Nothing selected" on its
            // own is a dead end.
            ui.label("Nothing selected", content.x(), y);
            ui.label("Click an entity in the outliner or viewport,",
                    content.x(), y + 20, UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
            ui.label("or add one from the toolbar.",
                    content.x(), y + 38, UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
            ui.endScrollPanel(y + 58);
            return;
        }
        if (selection.size() > 1) {
            y = buildMulti(ui, state, selection, content, y);
            ui.endScrollPanel(y);
            return;
        }
        Entity entity = selection.single();
        y = buildName(ui, input, state, scene, entity, content, y);
        y = buildTransform(ui, state, scene, entity, content, y);
        y = buildSection(ui, state, scene, entity, "AudioSource", content, y,
                startY -> buildAudio(ui, input, state, scene, entity, content, startY));
        y = buildSection(ui, state, scene, entity, "Camera", content, y,
                startY -> buildCamera(ui, state, scene, entity, content, startY));
        y = buildSection(ui, state, scene, entity, "IrradianceProbe", content, y,
                startY -> buildProbe(ui, state, scene, entity, content, startY));
        y = buildSection(ui, state, scene, entity, "Light", content, y,
                startY -> buildLight(ui, input, state, scene, entity, content, startY));
        y = buildSection(ui, state, scene, entity, "MeshRenderer", content, y,
                startY -> buildMeshRenderer(ui, input, state, scene, entity, content, startY));
        y = buildSection(ui, state, scene, entity, "Parent", content, y,
                startY -> buildParent(ui, scene, entity, content, startY));
        y = buildSection(ui, state, scene, entity, "SpriteRenderer", content, y,
                startY -> buildSprite(ui, input, state, scene, entity, content, startY));
        y = buildSection(ui, state, scene, entity, "TextRenderer", content, y,
                startY -> buildText(ui, input, state, scene, entity, content, startY));
        y = buildAddComponent(ui, state, scene, entity, content, y);
        ui.endScrollPanel(y);
    }

    // ------------------------------------------------------------------ sections

    private static float buildMulti(UiContext ui, EditorApp.EditorState state,
                                    EditorSelection selection, UiRect content, float y) {
        ui.label(selection.size() + " entities selected", content.x(), y);
        y += ROW;
        ui.label("Common Transform fields below; use the gizmo to move all at once",
                content.x(), y, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        y += ROW;
        y = buildMultiTransform(ui, state, selection, content, y);
        return y;
    }

    private static float buildName(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                                   Scene scene, Entity entity, UiRect content, float y) {
        ui.label("Name", content.x(), y);
        String id = fieldId(entity, "name");
        TextEdit edit = textFieldCommit(ui, input, id, scene.nameOf(entity),
                new UiRect(content.x() + 60, y, content.width() - 60, ROW), state);
        if (edit.committed()) {
            String wanted = edit.value().trim();
            if (wanted.isEmpty()) {
                state.status = "An entity needs a name - kept '" + scene.nameOf(entity) + "'";
            } else if (!wanted.equals(scene.nameOf(entity)) && nameTaken(scene, entity, wanted)) {
                state.status = "Name '" + wanted + "' is already taken";
            } else if (!wanted.equals(scene.nameOf(entity))) {
                execute(state, new SetPropertyCommand(scene, entity, Name.class,
                        new Name(scene.nameOf(entity)), new Name(wanted),
                        "Rename to " + wanted));
            }
        }
        return y + ROW;
    }

    private static float buildTransform(UiContext ui, EditorApp.EditorState state,
                                        Scene scene, Entity entity, UiRect content, float y) {
        Transform transform = scene.getComponent(entity, Transform.class);
        if (transform == null) {
            return y;
        }
        ui.label("Transform", content.x(), y, UiContext.TEXT_SIZE, UiContext.TEXT);
        y += ROW;
        String base = fieldId(entity, "transform");
        y = vec3Row(ui, base + ".position", "Position", transform.position(), STEP_POSITION,
                content, y, state, new Vec3Edit() {
                    @Override
                    public void applyLive(Vec3 value) {
                        scene.addComponent(entity, new Transform(value,
                                transform.rotationEulerDegrees(), transform.scale()));
                    }

                    @Override
                    public void commit(Vec3 before, Vec3 after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Transform.class,
                                new Transform(before, transform.rotationEulerDegrees(),
                                        transform.scale()),
                                new Transform(after, transform.rotationEulerDegrees(),
                                        transform.scale()),
                                "Move " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = vec3Row(ui, base + ".rotation", "Rotation", transform.rotationEulerDegrees(), STEP_ROTATION,
                content, y, state, new Vec3Edit() {
                    @Override
                    public void applyLive(Vec3 value) {
                        scene.addComponent(entity, new Transform(transform.position(),
                                value, transform.scale()));
                    }

                    @Override
                    public void commit(Vec3 before, Vec3 after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Transform.class,
                                new Transform(transform.position(), before, transform.scale()),
                                new Transform(transform.position(), after, transform.scale()),
                                "Rotate " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = vec3Row(ui, base + ".scale", "Scale", transform.scale(), STEP_SCALE,
                content, y, state, new Vec3Edit() {
                    @Override
                    public void applyLive(Vec3 value) {
                        scene.addComponent(entity, new Transform(transform.position(),
                                transform.rotationEulerDegrees(), clampedScale(value, state)));
                    }

                    @Override
                    public void commit(Vec3 before, Vec3 after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Transform.class,
                                new Transform(transform.position(), transform.rotationEulerDegrees(),
                                        clampedScale(before, state)),
                                new Transform(transform.position(), transform.rotationEulerDegrees(),
                                        clampedScale(after, state)),
                                "Scale " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        return y;
    }

    private static float buildMultiTransform(UiContext ui, EditorApp.EditorState state,
                                             EditorSelection selection, UiRect content, float y) {
        Scene scene = state.scene;
        List<Entity> withTransform = new ArrayList<>();
        for (Entity entity : selection.entities()) {
            if (scene.getComponent(entity, Transform.class) != null) {
                withTransform.add(entity);
            }
        }
        if (withTransform.isEmpty()) {
            ui.label("No Transform on the selection", content.x(), y);
            return y + ROW;
        }
        String[] axes = {"X", "Y", "Z"};
        for (int axis = 0; axis < 3; axis++) {
            for (String field : new String[]{"position", "rotation", "scale"}) {
                Float common = commonAxis(scene, withTransform, field, axis);
                String label = field + "." + axes[axis];
                if (common == null) {
                    ui.label(label, content.x(), y);
                    ui.label("-", content.x() + 120, y, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
                    y += ROW;
                    continue;
                }
                float step = field.equals("position") ? STEP_POSITION
                        : field.equals("rotation") ? STEP_ROTATION : STEP_SCALE;
                float value = common;
                String id = "multi:" + field + ":" + axis;
                UiContext.NumberEdit edit = ui.numberField(id, label, value, step,
                        new UiRect(content.x(), y, content.width(), ROW));
                if (edit.error() != null) {
                    state.status = edit.error();
                }
                if (edit.committed()) {
                    // The commit frame is handled first: on a drag's
                    // release frame the field's value already equals
                    // the live scene value (applied on the previous
                    // frame), so a "value changed" test would skip
                    // the commit and the drag would leave no undo
                    // entry. A scrubbed value is already applied
                    // (pushApplied); a typed value is not (execute).
                    boolean alreadyApplied = state.multiBase.containsKey(id);
                    Map<Entity, Transform> base = state.multiBase.remove(id);
                    if (base == null) {
                        base = new LinkedHashMap<>();
                        for (Entity entity : withTransform) {
                            base.put(entity, ComponentCopy.copyTransform(
                                    scene.getComponent(entity, Transform.class)));
                        }
                    }
                    float origin = axisValue(fieldValue(
                            base.values().iterator().next(), field), axis);
                    float delta = edit.value() - origin;
                    Map<Entity, Transform> after = applyMultiDelta(
                            state, withTransform, base, field, axis, delta);
                    if (Float.compare(delta, 0) != 0) {
                        if (alreadyApplied) {
                            for (Map.Entry<Entity, Transform> entry : after.entrySet()) {
                                scene.addComponent(entry.getKey(), entry.getValue());
                            }
                            state.undoStack.pushApplied(new MoveEntitiesCommand(scene, base, after,
                                    "Move " + withTransform.size() + " entities"));
                        } else {
                            // Nothing was applied live yet; execute applies it.
                            state.undoStack.execute(new MoveEntitiesCommand(scene, base, after,
                                    "Move " + withTransform.size() + " entities"));
                        }
                        state.dirty = true;
                        state.status = "Moved " + withTransform.size() + " entities";
                    }
                } else if (edit.value() != value) {
                    // The delta is always measured from the values
                    // the edit started from, not from the live value
                    // — the live value moves as the drag applies, so
                    // measuring from it would shrink every delta.
                    Map<Entity, Transform> base = state.multiBase.computeIfAbsent(id, k -> {
                        Map<Entity, Transform> snapshot = new LinkedHashMap<>();
                        for (Entity entity : withTransform) {
                            snapshot.put(entity, ComponentCopy.copyTransform(
                                    scene.getComponent(entity, Transform.class)));
                        }
                        return snapshot;
                    });
                    float origin = axisValue(fieldValue(
                            base.values().iterator().next(), field), axis);
                    float delta = edit.value() - origin;
                    Map<Entity, Transform> after = applyMultiDelta(
                            state, withTransform, base, field, axis, delta);
                    for (Map.Entry<Entity, Transform> entry : after.entrySet()) {
                        scene.addComponent(entry.getKey(), entry.getValue());
                    }
                }
                y += ROW;
            }
        }
        return y;
    }

    /**
     * The transforms a multi-select edit produces: every entity's
     * field shifted by the same delta from its base value.
     */
    private static Map<Entity, Transform> applyMultiDelta(EditorApp.EditorState state,
                                                            List<Entity> entities,
                                                            Map<Entity, Transform> base,
                                                            String field, int axis, float delta) {
        Map<Entity, Transform> after = new LinkedHashMap<>();
        for (Entity entity : entities) {
            Transform before = base.get(entity);
            Vec3 position = before.position();
            Vec3 rotation = before.rotationEulerDegrees();
            Vec3 scale = before.scale();
            if (field.equals("position")) {
                position = shift(position, axis, delta);
            } else if (field.equals("rotation")) {
                rotation = shift(rotation, axis, delta);
            } else {
                scale = shift(clampedScale(scale, state), axis, delta);
            }
            after.put(entity, new Transform(position, rotation, scale));
        }
        return after;
    }

    private static Float commonAxis(Scene scene, List<Entity> entities, String field, int axis) {
        Float common = null;
        for (Entity entity : entities) {
            Transform transform = scene.getComponent(entity, Transform.class);
            float component = axisValue(fieldValue(transform, field), axis);
            if (common == null) {
                common = component;
            } else if (Float.compare(common, component) != 0) {
                return null;
            }
        }
        return common;
    }

    private static Vec3 fieldValue(Transform transform, String field) {
        return field.equals("position") ? transform.position()
                : field.equals("rotation") ? transform.rotationEulerDegrees() : transform.scale();
    }

    private static float axisValue(Vec3 value, int axis) {
        return axis == 0 ? value.x() : axis == 1 ? value.y() : value.z();
    }

    private static Vec3 shift(Vec3 value, int axis, float delta) {
        return switch (axis) {
            case 0 -> new Vec3(value.x() + delta, value.y(), value.z());
            case 1 -> new Vec3(value.x(), value.y() + delta, value.z());
            default -> new Vec3(value.x(), value.y(), value.z() + delta);
        };
    }

    private static float buildCamera(UiContext ui, EditorApp.EditorState state,
                                     Scene scene, Entity entity, UiRect content, float y) {
        Camera camera = scene.getComponent(entity, Camera.class);
        if (camera == null) {
            return y;
        }
        y = removeButton(ui, state, scene, entity, Camera.class, content, y);
        String base = fieldId(entity, "camera");
        UiContext.DropdownEdit projection = ui.dropdown(base + ".projection",
                List.of("PERSPECTIVE", "ORTHOGRAPHIC"), camera.projection().name(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (projection.changed()) {
            Camera after = new Camera(Camera.Projection.valueOf(projection.value()),
                    camera.fovDegrees(), camera.orthoHalfHeight(), camera.near(), camera.far(),
                    camera.isMain(), camera.mode());
            execute(state, new SetPropertyCommand(scene, entity, Camera.class, camera, after,
                    "Set projection of " + scene.nameOf(entity)));
        }
        // The mode is a property of the camera entity (Chapter 15
        // §15.2): which mode this camera serves. All five modes
        // are offered; the director chooses between the scene's
        // cameras by mode.
        UiContext.DropdownEdit mode = ui.dropdown(base + ".mode",
                List.of("FIRST_PERSON", "THIRD_PERSON", "FREE", "ISOMETRIC", "TOP_DOWN"), camera.mode().name(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (mode.changed()) {
            Camera after = new Camera(camera.projection(),
                    camera.fovDegrees(), camera.orthoHalfHeight(), camera.near(), camera.far(),
                    camera.isMain(), CameraMode.valueOf(mode.value()));
            execute(state, new SetPropertyCommand(scene, entity, Camera.class, camera, after,
                    "Set mode of " + scene.nameOf(entity)));
        }
        y = scalarRow(ui, base + ".fov", "FOV", camera.fovDegrees(), 0.5f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new Camera(camera.projection(),
                                clampFov(value), camera.orthoHalfHeight(), camera.near(),
                                camera.far(), camera.isMain(), camera.mode()));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Camera.class,
                                new Camera(camera.projection(), clampFov(before),
                                        camera.orthoHalfHeight(), camera.near(), camera.far(),
                                        camera.isMain(), camera.mode()),
                                new Camera(camera.projection(), clampFov(after),
                                        camera.orthoHalfHeight(), camera.near(), camera.far(),
                                        camera.isMain(), camera.mode()),
                                "Set FOV of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = scalarRow(ui, base + ".ortho", "Ortho half-height", camera.orthoHalfHeight(), 0.1f,
                content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new Camera(camera.projection(),
                                camera.fovDegrees(), Math.max(0.1f, value), camera.near(),
                                camera.far(), camera.isMain(), camera.mode()));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Camera.class,
                                new Camera(camera.projection(), camera.fovDegrees(),
                                        Math.max(0.1f, before), camera.near(), camera.far(),
                                        camera.isMain(), camera.mode()),
                                new Camera(camera.projection(), camera.fovDegrees(),
                                        Math.max(0.1f, after), camera.near(), camera.far(),
                                        camera.isMain(), camera.mode()),
                                "Set ortho height of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = scalarRow(ui, base + ".near", "Near", camera.near(), 0.01f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new Camera(camera.projection(),
                                camera.fovDegrees(), camera.orthoHalfHeight(),
                                Math.max(0.01f, value), camera.far(), camera.isMain(), camera.mode()));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        // The Camera constructor clamps near/far
                        // itself, so no value typed here can break it.
                        commitProperty(state, new SetPropertyCommand(scene, entity, Camera.class,
                                new Camera(camera.projection(), camera.fovDegrees(),
                                        camera.orthoHalfHeight(), before, camera.far(),
                                        camera.isMain(), camera.mode()),
                                new Camera(camera.projection(), camera.fovDegrees(),
                                        camera.orthoHalfHeight(), after, camera.far(),
                                        camera.isMain(), camera.mode()),
                                "Set near plane of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = scalarRow(ui, base + ".far", "Far", camera.far(), 1.0f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new Camera(camera.projection(),
                                camera.fovDegrees(), camera.orthoHalfHeight(), camera.near(),
                                Math.max(camera.near() + 0.1f, value), camera.isMain(), camera.mode()));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Camera.class,
                                new Camera(camera.projection(), camera.fovDegrees(),
                                        camera.orthoHalfHeight(), camera.near(), before,
                                        camera.isMain(), camera.mode()),
                                new Camera(camera.projection(), camera.fovDegrees(),
                                        camera.orthoHalfHeight(), camera.near(), after,
                                        camera.isMain(), camera.mode()),
                                "Set far plane of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        boolean main = ui.checkbox(base + ".main", "Main camera", camera.isMain(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (main != camera.isMain()) {
            // Exactly one camera may be main: setting this one
            // unsets the others, in the same undo step.
            List<EditorCommand> commands = new ArrayList<>();
            for (Entity other : scene.entitiesWith(Camera.class)) {
                Camera otherCamera = scene.getComponent(other, Camera.class);
                if (otherCamera != null && otherCamera.isMain() && !other.equals(entity)) {
                    commands.add(new SetPropertyCommand(scene, other, Camera.class, otherCamera,
                            new Camera(otherCamera.projection(), otherCamera.fovDegrees(),
                                    otherCamera.orthoHalfHeight(), otherCamera.near(),
                                    otherCamera.far(), false, otherCamera.mode()),
                            "Unset main camera of " + scene.nameOf(other)));
                }
            }
            commands.add(new SetPropertyCommand(scene, entity, Camera.class, camera,
                    new Camera(camera.projection(), camera.fovDegrees(), camera.orthoHalfHeight(),
                            camera.near(), camera.far(), main, camera.mode()),
                    "Set main camera to " + scene.nameOf(entity)));
            execute(state, new CompositeCommand(commands,
                    "Set main camera to " + scene.nameOf(entity)));
        }
        return y;
    }

    private static float clampFov(float fovDegrees) {
        return Math.min(179, Math.max(1, fovDegrees));
    }

    private static float buildProbe(UiContext ui, EditorApp.EditorState state,
                                    Scene scene, Entity entity, UiRect content, float y) {
        IrradianceProbe probe = scene.getComponent(entity, IrradianceProbe.class);
        if (probe == null) {
            return y;
        }
        y = removeButton(ui, state, scene, entity, IrradianceProbe.class, content, y);
        String base = fieldId(entity, "probe");
        y = scalarRow(ui, base + ".radius", "Influence radius", probe.influenceRadius(), 0.1f,
                content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity,
                                new IrradianceProbe(Math.max(0.1f, value)));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity,
                                IrradianceProbe.class,
                                new IrradianceProbe(Math.max(0.1f, before)),
                                new IrradianceProbe(Math.max(0.1f, after)),
                                "Set probe radius of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        ui.label(probe.isBaked() ? "Baked" : "Not baked yet",
                content.x(), y, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        return y + ROW;
    }

    private static float buildLight(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                                    Scene scene, Entity entity, UiRect content, float y) {
        Light light = scene.getComponent(entity, Light.class);
        if (light == null) {
            return y;
        }
        y = removeButton(ui, state, scene, entity, Light.class, content, y);
        String base = fieldId(entity, "light");
        UiContext.DropdownEdit type = ui.dropdown(base + ".type",
                List.of("DIRECTIONAL", "POINT", "SPOT"), light.type().name(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (type.changed()) {
            try {
                Light after = new Light(Light.Type.valueOf(type.value()), light.colour(),
                        light.intensity(), light.range(), light.innerConeDegrees(),
                        light.outerConeDegrees(), light.castShadow(), light.shadowMapSize());
                execute(state, new SetPropertyCommand(scene, entity, Light.class, light, after,
                        "Set light type of " + scene.nameOf(entity)));
            } catch (IllegalArgumentException e) {
                // A point light cannot cast shadows: switching a
                // shadow-casting light to POINT is refused, with
                // the reason in the status bar, not a crash.
                state.status = "Cannot change light type: " + e.getMessage();
            }
        }
        y = colourRow(ui, input, base + ".colour", "Colour", light.colour(), content, y, state,
                colour -> execute(state, new SetPropertyCommand(scene, entity, Light.class,
                        light, new Light(light.type(), colour, light.intensity(), light.range(),
                                light.innerConeDegrees(), light.outerConeDegrees(),
                                light.castShadow(), light.shadowMapSize()),
                        "Set colour of " + scene.nameOf(entity))),
                colour -> scene.addComponent(entity, new Light(light.type(), colour,
                        light.intensity(), light.range(), light.innerConeDegrees(),
                        light.outerConeDegrees(), light.castShadow(), light.shadowMapSize())));
        y = scalarRow(ui, base + ".intensity", "Intensity", light.intensity(), 0.1f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, withIntensity(light, Math.max(0, value)));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Light.class,
                                withIntensity(light, Math.max(0, before)),
                                withIntensity(light, Math.max(0, after)),
                                "Set intensity of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = scalarRow(ui, base + ".range", "Range", light.range(), 0.5f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, withRange(light, Math.max(0.1f, value)));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Light.class,
                                withRange(light, Math.max(0.1f, before)),
                                withRange(light, Math.max(0.1f, after)),
                                "Set range of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = scalarRow(ui, base + ".inner", "Inner cone", light.innerConeDegrees(), 1.0f,
                content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, withCones(light,
                                clampCone(value, light.outerConeDegrees() - 1),
                                light.outerConeDegrees()));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Light.class,
                                withCones(light, clampCone(before, light.outerConeDegrees() - 1),
                                        light.outerConeDegrees()),
                                withCones(light, clampCone(after, light.outerConeDegrees() - 1),
                                        light.outerConeDegrees()),
                                "Set inner cone of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = scalarRow(ui, base + ".outer", "Outer cone", light.outerConeDegrees(), 1.0f,
                content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, withCones(light, light.innerConeDegrees(),
                                clampCone(value, light.innerConeDegrees() + 1, 90)));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity, Light.class,
                                withCones(light, light.innerConeDegrees(),
                                        clampCone(before, light.innerConeDegrees() + 1, 90)),
                                withCones(light, light.innerConeDegrees(),
                                        clampCone(after, light.innerConeDegrees() + 1, 90)),
                                "Set outer cone of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        boolean shadow = ui.checkbox(base + ".shadow", "Cast shadow", light.castShadow(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (shadow != light.castShadow()) {
            try {
                Light after = new Light(light.type(), light.colour(), light.intensity(), light.range(),
                        light.innerConeDegrees(), light.outerConeDegrees(), shadow,
                        light.shadowMapSize());
                execute(state, new SetPropertyCommand(scene, entity, Light.class, light, after,
                        "Set shadow of " + scene.nameOf(entity)));
            } catch (IllegalArgumentException e) {
                state.status = "Cannot change shadow: " + e.getMessage();
            }
        }
        // Shadow map size is a dropdown of the valid powers of
        // two — a scrubbed number field would land on sizes the
        // Light constructor refuses (960, 1088, …).
        List<String> sizes = List.of("64", "128", "256", "512", "1024", "2048", "4096");
        UiContext.DropdownEdit size = ui.dropdown(base + ".shadowmap", sizes,
                String.valueOf(light.shadowMapSize()),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (size.changed()) {
            int wanted = Integer.parseInt(size.value());
            execute(state, new SetPropertyCommand(scene, entity, Light.class, light,
                    withShadowMap(light, wanted),
                    "Set shadow map of " + scene.nameOf(entity)));
        }
        return y;
    }

    /** Clamps a cone angle to [0, max]. */
    private static float clampCone(float value, float max) {
        return Math.min(max, Math.max(0, value));
    }

    /** Clamps a cone angle to [min, max]. */
    private static float clampCone(float value, float min, float max) {
        return Math.min(max, Math.max(min, value));
    }

    private static Light withIntensity(Light light, float intensity) {
        return new Light(light.type(), light.colour(), intensity, light.range(),
                light.innerConeDegrees(), light.outerConeDegrees(), light.castShadow(),
                light.shadowMapSize());
    }

    private static Light withRange(Light light, float range) {
        return new Light(light.type(), light.colour(), light.intensity(), range,
                light.innerConeDegrees(), light.outerConeDegrees(), light.castShadow(),
                light.shadowMapSize());
    }

    private static Light withCones(Light light, float inner, float outer) {
        return new Light(light.type(), light.colour(), light.intensity(), light.range(),
                inner, outer, light.castShadow(), light.shadowMapSize());
    }

    private static Light withShadowMap(Light light, int size) {
        return new Light(light.type(), light.colour(), light.intensity(), light.range(),
                light.innerConeDegrees(), light.outerConeDegrees(), light.castShadow(), size);
    }

    private static float buildMeshRenderer(UiContext ui, InputSnapshot input,
                                           EditorApp.EditorState state,
                                           Scene scene, Entity entity, UiRect content, float y) {
        MeshRenderer mesh = scene.getComponent(entity, MeshRenderer.class);
        if (mesh == null) {
            return y;
        }
        y = removeButton(ui, state, scene, entity, MeshRenderer.class, content, y);
        String base = fieldId(entity, "mesh");
        y = assetRow(ui, input, base + ".mesh", "Mesh", mesh.meshAssetId(), content, y, state,
                assetId -> execute(state, new SetPropertyCommand(scene, entity, MeshRenderer.class,
                        mesh, new MeshRenderer(assetId, mesh.materialAssetId(), mesh.visible(),
                                mesh.layer()),
                        "Set mesh of " + scene.nameOf(entity))));
        y = assetRow(ui, input, base + ".material", "Material", mesh.materialAssetId(), content, y, state,
                assetId -> execute(state, new SetPropertyCommand(scene, entity, MeshRenderer.class,
                        mesh, new MeshRenderer(mesh.meshAssetId(), assetId, mesh.visible(),
                                mesh.layer()),
                        "Set material of " + scene.nameOf(entity))));
        boolean visible = ui.checkbox(base + ".visible", "Visible", mesh.visible(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (visible != mesh.visible()) {
            execute(state, new SetPropertyCommand(scene, entity, MeshRenderer.class, mesh,
                    new MeshRenderer(mesh.meshAssetId(), mesh.materialAssetId(), visible, mesh.layer()),
                    (visible ? "Show " : "Hide ") + scene.nameOf(entity)));
        }
        y = scalarRow(ui, base + ".layer", "Layer", mesh.layer(), 1.0f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new MeshRenderer(mesh.meshAssetId(),
                                mesh.materialAssetId(), mesh.visible(), (int) value));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity,
                                MeshRenderer.class,
                                new MeshRenderer(mesh.meshAssetId(), mesh.materialAssetId(),
                                        mesh.visible(), (int) before),
                                new MeshRenderer(mesh.meshAssetId(), mesh.materialAssetId(),
                                        mesh.visible(), (int) after),
                                "Set layer of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        return y;
    }

    private static float buildParent(UiContext ui, Scene scene, Entity entity,
                                     UiRect content, float y) {
        Parent parent = scene.getComponent(entity, Parent.class);
        if (parent == null) {
            return y;
        }
        Entity parentEntity = scene.getEntity(parent.parentEntityId());
        ui.label("Parent: " + (parentEntity == null ? "(missing)" : scene.nameOf(parentEntity))
                        + " (reparent in Outliner)",
                content.x(), y, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        return y + ROW;
    }

    private static float buildSprite(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                                     Scene scene, Entity entity, UiRect content, float y) {
        SpriteRenderer sprite = scene.getComponent(entity, SpriteRenderer.class);
        if (sprite == null) {
            return y;
        }
        y = removeButton(ui, state, scene, entity, SpriteRenderer.class, content, y);
        String base = fieldId(entity, "sprite");
        y = assetRow(ui, input, base + ".texture", "Texture", sprite.textureAssetId(), content, y, state,
                assetId -> execute(state, new SetPropertyCommand(scene, entity, SpriteRenderer.class,
                        sprite, new SpriteRenderer(assetId, sprite.pixelsPerUnit(),
                                sprite.billboard(), sprite.visible(), sprite.layer()),
                        "Set sprite texture of " + scene.nameOf(entity))));
        y = scalarRow(ui, base + ".ppu", "Pixels per unit", sprite.pixelsPerUnit(), 1.0f,
                content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new SpriteRenderer(sprite.textureAssetId(),
                                Math.max(1, value), sprite.billboard(), sprite.visible(),
                                sprite.layer()));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity,
                                SpriteRenderer.class,
                                new SpriteRenderer(sprite.textureAssetId(), Math.max(1, before),
                                        sprite.billboard(), sprite.visible(), sprite.layer()),
                                new SpriteRenderer(sprite.textureAssetId(), Math.max(1, after),
                                        sprite.billboard(), sprite.visible(), sprite.layer()),
                                "Set pixels per unit of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        boolean billboard = ui.checkbox(base + ".billboard", "Billboard", sprite.billboard(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (billboard != sprite.billboard()) {
            execute(state, new SetPropertyCommand(scene, entity, SpriteRenderer.class, sprite,
                    new SpriteRenderer(sprite.textureAssetId(), sprite.pixelsPerUnit(), billboard,
                            sprite.visible(), sprite.layer()),
                    "Set billboard of " + scene.nameOf(entity)));
        }
        boolean visible = ui.checkbox(base + ".visible", "Visible", sprite.visible(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (visible != sprite.visible()) {
            execute(state, new SetPropertyCommand(scene, entity, SpriteRenderer.class, sprite,
                    new SpriteRenderer(sprite.textureAssetId(), sprite.pixelsPerUnit(),
                            sprite.billboard(), visible, sprite.layer()),
                    "Set visibility of " + scene.nameOf(entity)));
        }
        y = scalarRow(ui, base + ".layer", "Layer", sprite.layer(), 1.0f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new SpriteRenderer(sprite.textureAssetId(),
                                sprite.pixelsPerUnit(), sprite.billboard(), sprite.visible(),
                                (int) value));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity,
                                SpriteRenderer.class,
                                new SpriteRenderer(sprite.textureAssetId(), sprite.pixelsPerUnit(),
                                        sprite.billboard(), sprite.visible(), (int) before),
                                new SpriteRenderer(sprite.textureAssetId(), sprite.pixelsPerUnit(),
                                        sprite.billboard(), sprite.visible(), (int) after),
                                "Set layer of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        return y;
    }

    private static float buildText(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                                   Scene scene, Entity entity, UiRect content, float y) {
        TextRenderer text = scene.getComponent(entity, TextRenderer.class);
        if (text == null) {
            return y;
        }
        y = removeButton(ui, state, scene, entity, TextRenderer.class, content, y);
        String base = fieldId(entity, "text");
        ui.label("Text", content.x(), y);
        TextEdit edit = textFieldCommit(ui, input, base + ".text", text.text(),
                new UiRect(content.x() + 60, y, content.width() - 60, ROW), state);
        if (edit.committed()) {
            execute(state, new SetPropertyCommand(scene, entity, TextRenderer.class, text,
                    new TextRenderer(edit.value(), text.worldHeight(), text.colour(),
                            text.billboard(), text.visible(), text.layer()),
                    "Set text of " + scene.nameOf(entity)));
        }
        y += ROW;
        y = scalarRow(ui, base + ".height", "World height", text.worldHeight(), 0.01f,
                content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new TextRenderer(text.text(),
                                Math.max(0.01f, value), text.colour(), text.billboard(),
                                text.visible(), text.layer()));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity,
                                TextRenderer.class,
                                new TextRenderer(text.text(), Math.max(0.01f, before),
                                        text.colour(), text.billboard(), text.visible(),
                                        text.layer()),
                                new TextRenderer(text.text(), Math.max(0.01f, after),
                                        text.colour(), text.billboard(), text.visible(),
                                        text.layer()),
                                "Set text height of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        y = colourRow(ui, input, base + ".colour", "Colour", text.colour(), content, y, state,
                colour -> execute(state, new SetPropertyCommand(scene, entity, TextRenderer.class,
                        text, new TextRenderer(text.text(), text.worldHeight(), colour,
                                text.billboard(), text.visible(), text.layer()),
                        "Set text colour of " + scene.nameOf(entity))),
                colour -> scene.addComponent(entity, new TextRenderer(text.text(),
                        text.worldHeight(), colour, text.billboard(), text.visible(),
                        text.layer())));
        boolean billboard = ui.checkbox(base + ".billboard", "Billboard", text.billboard(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (billboard != text.billboard()) {
            execute(state, new SetPropertyCommand(scene, entity, TextRenderer.class, text,
                    new TextRenderer(text.text(), text.worldHeight(), text.colour(), billboard,
                            text.visible(), text.layer()),
                    "Set billboard of " + scene.nameOf(entity)));
        }
        boolean visible = ui.checkbox(base + ".visible", "Visible", text.visible(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (visible != text.visible()) {
            execute(state, new SetPropertyCommand(scene, entity, TextRenderer.class, text,
                    new TextRenderer(text.text(), text.worldHeight(), text.colour(),
                            text.billboard(), visible, text.layer()),
                    "Set visibility of " + scene.nameOf(entity)));
        }
        y = scalarRow(ui, base + ".layer", "Layer", text.layer(), 1.0f, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float value) {
                        scene.addComponent(entity, new TextRenderer(text.text(),
                                text.worldHeight(), text.colour(), text.billboard(), text.visible(),
                                (int) value));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity,
                                TextRenderer.class,
                                new TextRenderer(text.text(), text.worldHeight(), text.colour(),
                                        text.billboard(), text.visible(), (int) before),
                                new TextRenderer(text.text(), text.worldHeight(), text.colour(),
                                        text.billboard(), text.visible(), (int) after),
                                "Set layer of " + scene.nameOf(entity)), alreadyApplied);
                    }
                });
        return y;
    }

    /**
     * The audio source section (Chapter 05 §5.3): clip picker,
     * volume / pitch / distances / rolloff, bus, loop /
     * spatial / playOnAwake, and two preview buttons — "Play
     * clip" plays this source's clip once from its position,
     * "Test sound" plays the named reference clip
     * (Chapter 05 §5.8) on this source's bus. Both are
     * previews only: they do not start Play mode and do not
     * touch the scene, so they need no undo entry.
     */
    private static float buildAudio(UiContext ui, InputSnapshot input, EditorApp.EditorState state,
                                    Scene scene, Entity entity, UiRect content, float y) {
        AudioSource source = scene.getComponent(entity, AudioSource.class);
        if (source == null) {
            return y;
        }
        y = removeButton(ui, state, scene, entity, AudioSource.class, content, y);
        String base = fieldId(entity, "audio");
        y = assetRow(ui, input, base + ".clip", "Clip", source.clipAssetId(), content, y, state,
                assetId -> execute(state, new SetPropertyCommand(scene, entity, AudioSource.class,
                        source, source.withClip(assetId),
                        "Set audio clip of " + scene.nameOf(entity))));
        y = audioScalarRow(ui, base + ".volume", "Volume", source.volume(), 0.05f,
                content, y, state, scene, entity, source,
                (s, v) -> s.withVolume(Math.min(2f, Math.max(0f, v))));
        y = audioScalarRow(ui, base + ".pitch", "Pitch", source.pitch(), 0.05f,
                content, y, state, scene, entity, source,
                (s, v) -> s.withPitch(Math.min(4f, Math.max(0.01f, v))));
        UiContext.DropdownEdit bus = ui.dropdown(base + ".bus",
                List.of("MASTER", "MUSIC", "SFX", "AMBIENT", "VOICE"), source.bus().name(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (bus.changed()) {
            execute(state, new SetPropertyCommand(scene, entity, AudioSource.class,
                    source, source.withBus(AudioBus.valueOf(bus.value())),
                    "Set audio bus of " + scene.nameOf(entity)));
        }
        boolean loop = ui.checkbox(base + ".loop", "Loop", source.loop(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (loop != source.loop()) {
            execute(state, new SetPropertyCommand(scene, entity, AudioSource.class,
                    source, source.withLoop(loop),
                    "Set audio loop of " + scene.nameOf(entity)));
        }
        boolean spatial = ui.checkbox(base + ".spatial", "Spatial", source.spatial(),
                new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (spatial != source.spatial()) {
            execute(state, new SetPropertyCommand(scene, entity, AudioSource.class,
                    source, source.withSpatial(spatial),
                    "Set audio spatial of " + scene.nameOf(entity)));
        }
        boolean playOnAwake = ui.checkbox(base + ".playOnAwake", "Play on awake",
                source.playOnAwake(), new UiRect(content.x(), y, content.width(), ROW));
        y += ROW;
        if (playOnAwake != source.playOnAwake()) {
            execute(state, new SetPropertyCommand(scene, entity, AudioSource.class,
                    source, source.withPlayOnAwake(playOnAwake),
                    "Set audio play on awake of " + scene.nameOf(entity)));
        }
        y = audioScalarRow(ui, base + ".minDistance", "Min distance", source.minDistance(), 0.5f,
                content, y, state, scene, entity, source,
                (s, v) -> s.withMinDistance(Math.max(0.01f, v)));
        y = audioScalarRow(ui, base + ".maxDistance", "Max distance", source.maxDistance(), 1.0f,
                content, y, state, scene, entity, source,
                (s, v) -> s.withMaxDistance(Math.max(s.minDistance(), v)));
        y = audioScalarRow(ui, base + ".rolloff", "Rolloff", source.rolloff(), 0.1f,
                content, y, state, scene, entity, source,
                (s, v) -> s.withRolloff(Math.max(0f, v)));
        if (state.audioManager != null) {
            if (ui.button(base + ".playClip", "Play clip",
                    new UiRect(content.x(), y, content.width() / 2, ROW))) {
                Transform transform = scene.getComponent(entity, Transform.class);
                Vec3 position = transform == null ? Vec3.ZERO : transform.worldPosition();
                state.audioManager.play(source.clipAssetId(),
                        new AudioManager.AudioPlayParams(source.bus(), source.volume(),
                                source.pitch(), false, source.spatial(), position, Vec3.ZERO,
                                source.minDistance(), source.maxDistance(), source.rolloff()));
                state.status = "Playing '" + source.clipAssetId() + "'";
            }
            if (ui.button(base + ".testSound", "Test sound",
                    new UiRect(content.x() + content.width() / 2, y, content.width() / 2, ROW))) {
                state.audioManager.playTestSound(source.bus());
                state.status = "Test sound on " + source.bus() + " bus";
            }
            y += ROW;
        }
        return y;
    }

    /** One float field of an AudioSource, as a scalar row with live scrub and one undo entry. */
    private static float audioScalarRow(UiContext ui, String id, String label, float value, float step,
                                        UiRect content, float y, EditorApp.EditorState state,
                                        Scene scene, Entity entity, AudioSource source,
                                        java.util.function.BiFunction<AudioSource, Float, AudioSource> edit) {
        return scalarRow(ui, id, label, value, step, content, y, state,
                new ScalarEdit() {
                    @Override
                    public void applyLive(float v) {
                        scene.addComponent(entity, edit.apply(source, v));
                    }

                    @Override
                    public void commit(float before, float after, boolean alreadyApplied) {
                        commitProperty(state, new SetPropertyCommand(scene, entity,
                                AudioSource.class, edit.apply(source, before),
                                edit.apply(source, after),
                                "Set " + label.toLowerCase(Locale.ROOT) + " of "
                                        + scene.nameOf(entity)), alreadyApplied);
                    }
                });
    }

    private static float buildAddComponent(UiContext ui, EditorApp.EditorState state,
                                           Scene scene, Entity entity, UiRect content, float y) {
        List<String> missing = ComponentTypes.missingNames(scene, entity);
        if (missing.isEmpty()) {
            return y;
        }
        // One row: label, dropdown, Add button. A two-row version
        // spilled the panel at the default details height.
        ui.label("Add", content.x(), y, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        // The dropdown's selection is remembered in the state:
        // the widget itself forgets it every frame, so passing
        // the first option each time would lose the user's pick
        // before they reach the Add button.
        String selected = state.addComponentChoice;
        if (selected == null || !missing.contains(selected)) {
            selected = missing.get(0);
        }
        UiContext.DropdownEdit choice = ui.dropdown(fieldId(entity, "add-component"), missing,
                selected, new UiRect(content.x() + 44, y, content.width() - 44 - 70, ROW));
        state.addComponentChoice = choice.value();
        if (ui.button(fieldId(entity, "add-component-go"), "Add",
                new UiRect(content.x() + content.width() - 64, y, 64, ROW))) {
            String wanted = state.addComponentChoice;
            ComponentTypes.byName(wanted).ifPresent(type -> {
                try {
                    execute(state, new AddComponentCommand(scene, entity, type.factory().get()));
                } catch (IllegalArgumentException e) {
                    state.status = e.getMessage();
                }
            });
            state.addComponentChoice = null;
        }
        return y + ROW;
    }

    // ------------------------------------------------------------------ section plumbing

    /**
     * One collapsible component section: a header that toggles it,
     * then the fields when open. A section with no component on
     * the entity is skipped entirely. Transform has no header
     * (it is always shown, first) and no remove button.
     */
    private static float buildSection(UiContext ui, EditorApp.EditorState state,
                                      Scene scene, Entity entity, String type,
                                      UiRect content, float y, SectionFields fields) {
        if (!hasComponent(scene, entity, type)) {
            return y;
        }
        boolean collapsed = state.collapsedSections.contains(type);
        String header = (collapsed ? "> " : "v ") + type;
        if (ui.button(fieldId(entity, "section:" + type), header,
                new UiRect(content.x(), y, content.width(), ROW))) {
            if (collapsed) {
                state.collapsedSections.remove(type);
            } else {
                state.collapsedSections.add(type);
            }
            return y + ROW;
        }
        y += ROW;
        if (collapsed) {
            return y;
        }
        return fields.build(y);
    }

    private static boolean hasComponent(Scene scene, Entity entity, String type) {
        return switch (type) {
            case "Camera" -> scene.hasComponent(entity, Camera.class);
            case "IrradianceProbe" -> scene.hasComponent(entity, IrradianceProbe.class);
            case "Light" -> scene.hasComponent(entity, Light.class);
            case "MeshRenderer" -> scene.hasComponent(entity, MeshRenderer.class);
            case "Parent" -> scene.hasComponent(entity, Parent.class);
            case "SpriteRenderer" -> scene.hasComponent(entity, SpriteRenderer.class);
            case "TextRenderer" -> scene.hasComponent(entity, TextRenderer.class);
            default -> false;
        };
    }

    /**
     * The "Remove" button for a component section: the first
     * click arms it ("Confirm?"), the second removes the
     * component. Removing a light or a mesh renderer deletes
     * its settings, so the arm step is the confirmation the
     * plan asks for.
     */
    private static float removeButton(UiContext ui, EditorApp.EditorState state,
                                      Scene scene, Entity entity,
                                      Class<? extends scene.Component> type,
                                      UiRect content, float y) {
        String key = entity.id + ":" + type.getSimpleName();
        boolean armed = key.equals(state.removeArmed);
        if (ui.button(fieldId(entity, "remove:" + type.getSimpleName()),
                armed ? "Confirm remove?" : "Remove " + type.getSimpleName(),
                new UiRect(content.x(), y, content.width(), ROW))) {
            if (armed) {
                state.removeArmed = null;
                execute(state, new RemoveComponentCommand(scene, entity, type));
            } else {
                state.removeArmed = key;
            }
        }
        return y + ROW;
    }

    // ------------------------------------------------------------------ field widgets

    /** A Vec3 as three number fields on one row: label, then X / Y / Z. */
    private static float vec3Row(UiContext ui, String baseId, String label, Vec3 value, float step,
                                 UiRect content, float y, EditorApp.EditorState state, Vec3Edit edit) {
        ui.label(label, content.x(), y);
        float fieldWidth = (content.width() - 90) / 3;
        float x = content.x() + 90;
        float[] current = {value.x(), value.y(), value.z()};
        String[] axes = {"x", "y", "z"};
        for (int axis = 0; axis < 3; axis++) {
            String id = baseId + "." + axes[axis];
            UiContext.NumberEdit result = ui.numberField(id, axes[axis].toUpperCase(),
                    current[axis], step,
                    new UiRect(x, y, fieldWidth - 4, ROW));
            if (result.error() != null) {
                state.status = result.error();
            }
            if (result.committed()) {
                // The commit frame must be handled first: on a
                // drag's release frame the field's value already
                // equals the live scene value (applied on the
                // previous frame), so a "value changed" test would
                // skip the commit and the drag would leave no undo
                // entry. A scrubbed value is already applied
                // (pushApplied); a typed value is not (execute).
                Float beforeBoxed = state.scrubBefore.remove(id);
                float before = beforeBoxed == null ? current[axis] : beforeBoxed;
                if (result.value() != before) {
                    edit.commit(withAxis(value, axis, before),
                            withAxis(value, axis, result.value()), beforeBoxed != null);
                }
            } else if (result.value() != current[axis]) {
                // Whether the value was already applied live on an
                // earlier frame of this drag: that decides between
                // pushApplied (drag) and execute (typed value).
                if (!state.scrubBefore.containsKey(id)) {
                    state.scrubBefore.put(id, current[axis]);
                }
                edit.applyLive(withAxis(value, axis, result.value()));
            }
            x += fieldWidth;
        }
        return y + ROW;
    }

    /** A single float as one number field on a row. */
    private static float scalarRow(UiContext ui, String id, String label, float value, float step,
                                   UiRect content, float y, EditorApp.EditorState state,
                                   ScalarEdit edit) {
        UiContext.NumberEdit result = ui.numberField(id, label, value, step,
                new UiRect(content.x(), y, content.width(), ROW));
        if (result.error() != null) {
            state.status = result.error();
        }
        if (result.committed()) {
            // See vec3Row: the commit frame is handled first, or a
            // drag's release is lost (its value already equals the
            // live scene value by then).
            Float beforeBoxed = state.scrubBefore.remove(id);
            float before = beforeBoxed == null ? value : beforeBoxed;
            if (result.value() != before) {
                edit.commit(before, result.value(), beforeBoxed != null);
            }
        } else if (result.value() != value) {
            if (!state.scrubBefore.containsKey(id)) {
                state.scrubBefore.put(id, value);
            }
            edit.applyLive(result.value());
        }
        return y + ROW;
    }

    /**
     * A colour: a swatch (sRGB), three 0..1 fields (the linear
     * components), and a hex field (sRGB, Enter to confirm).
     * Scrubbing below 0 is clamped — a negative colour is
     * refused by the Light and TextRenderer constructors.
     */
    private static float colourRow(UiContext ui, InputSnapshot input, String baseId, String label,
                                   Vec3 linear, UiRect content, float y, EditorApp.EditorState state,
                                   java.util.function.Consumer<Vec3> commit,
                                   java.util.function.Consumer<Vec3> applyLive) {
        float[] srgb = Srgb.toSrgb(linear.x(), linear.y(), linear.z());
        int swatch = 0xFF000000
                | (Math.round(srgb[0] * 255) << 16)
                | (Math.round(srgb[1] * 255) << 8)
                | Math.round(srgb[2] * 255);
        ui.fill(new UiRect(content.x(), y, 24, ROW), swatch);
        float afterSwatch = content.x() + 28;
        UiRect rest = new UiRect(afterSwatch, y, content.x() + content.width() - afterSwatch, ROW);
        y = vec3Row(ui, baseId, label, linear, STEP_COLOUR, rest, y, state, new Vec3Edit() {
            @Override
            public void applyLive(Vec3 value) {
                applyLive.accept(clampColour(value));
            }

            @Override
            public void commit(Vec3 before, Vec3 after, boolean alreadyApplied) {
                commit.accept(clampColour(after));
            }
        });
        String hex = String.format(Locale.ROOT, "#%02X%02X%02X",
                Math.round(srgb[0] * 255), Math.round(srgb[1] * 255), Math.round(srgb[2] * 255));
        TextEdit edit = textFieldCommit(ui, input, baseId + ".hex", hex,
                new UiRect(content.x(), y, content.width(), ROW), state);
        if (edit.committed()) {
            try {
                Vec3 parsed = parseHex(edit.value());
                commit.accept(parsed);
            } catch (IllegalArgumentException e) {
                state.status = "Not a colour: '" + edit.value() + "' - use #RRGGBB";
            }
        }
        return y + ROW;
    }

    private static Vec3 clampColour(Vec3 colour) {
        return new Vec3(Math.max(0, colour.x()), Math.max(0, colour.y()), Math.max(0, colour.z()));
    }

    /** An asset id: a text field (Enter to confirm) and a Pick button that opens the browser. */
    private static float assetRow(UiContext ui, InputSnapshot input, String baseId, String label,
                                  String assetId, UiRect content, float y, EditorApp.EditorState state,
                                  java.util.function.Consumer<String> commit) {
        ui.label(label, content.x(), y);
        TextEdit edit = textFieldCommit(ui, input, baseId, assetId,
                new UiRect(content.x() + 60, y, content.width() - 130, ROW), state);
        if (edit.committed() && !edit.value().equals(assetId)) {
            if (edit.value().isBlank()) {
                state.status = "An asset id cannot be blank - kept '" + assetId + "'";
            } else {
                commit.accept(edit.value());
            }
        }
        String picking = baseId.equals(state.pickField) ? "Picking..." : "Pick";
        if (ui.button(baseId + ".pick", picking,
                new UiRect(content.x() + content.width() - 64, y, 64, ROW))) {
            state.pickField = baseId.equals(state.pickField) ? null : baseId;
            state.status = state.pickField == null
                    ? "Pick cancelled"
                    : "Pick an asset in the Content Browser (Esc to cancel)";
        }
        return y + ROW;
    }

    // ------------------------------------------------------------------ helpers

    private static String fieldId(Entity entity, String field) {
        return "details:" + entity.id + ":" + field;
    }

    private static Vec3 withAxis(Vec3 value, int axis, float component) {
        return switch (axis) {
            case 0 -> new Vec3(component, value.y(), value.z());
            case 1 -> new Vec3(value.x(), component, value.z());
            default -> new Vec3(value.x(), value.y(), component);
        };
    }

    /** A zero scale is clamped to 0.0001 with a warning (Chapter 02 rule, §4.4). */
    private static Vec3 clampedScale(Vec3 scale, EditorApp.EditorState state) {
        if (scale.x() == 0 || scale.y() == 0 || scale.z() == 0) {
            state.status = "Scale 0 is not allowed - clamped to 0.0001";
            return new Vec3(
                    scale.x() == 0 ? 0.0001f : scale.x(),
                    scale.y() == 0 ? 0.0001f : scale.y(),
                    scale.z() == 0 ? 0.0001f : scale.z());
        }
        return scale;
    }

    private static boolean nameTaken(Scene scene, Entity entity, String name) {
        for (Entity other : scene.entities()) {
            if (!other.equals(entity) && scene.nameOf(other).equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** Parses #RRGGBB (sRGB) into linear RGB. */
    private static Vec3 parseHex(String text) {
        String hex = text == null ? "" : text.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        if (hex.length() != 6) {
            throw new IllegalArgumentException("A hex colour is #RRGGBB");
        }
        int rgb;
        try {
            rgb = Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("A hex colour is #RRGGBB", e);
        }
        float[] linear = Srgb.toLinear(((rgb >> 16) & 0xFF) / 255.0f,
                ((rgb >> 8) & 0xFF) / 255.0f, (rgb & 0xFF) / 255.0f);
        return new Vec3(linear[0], linear[1], linear[2]);
    }

    /**
     * A text field that commits on Enter and cancels on Escape:
     * while focused the typed text is fed back in every frame
     * (the widget re-derives its text from the value passed in),
     * so the in-progress text lives in the editor state. When
     * focus leaves, {@code committed} is true only when Enter
     * was pressed (or the field was left by clicking away) and
     * the text actually changed. Escape returns the original
     * value with {@code committed} false.
     */
    private static TextEdit textFieldCommit(UiContext ui, InputSnapshot input, String id,
                                            String current, UiRect rect,
                                            EditorApp.EditorState state) {
        String shown = state.textEditText.getOrDefault(id, current);
        String returned = ui.textField(id, shown, rect);
        boolean nowFocused = id.equals(ui.focusedTextField());
        if (nowFocused) {
            state.textEditText.put(id, returned);
            state.textEditBefore.putIfAbsent(id, current);
            return new TextEdit(returned, false);
        }
        if (state.textEditBefore.containsKey(id)) {
            String before = state.textEditBefore.remove(id);
            state.textEditText.remove(id);
            boolean escaped = input != null && input.keysPressed().contains("ESCAPE");
            return new TextEdit(escaped ? before : returned, !escaped && !returned.equals(before));
        }
        state.textEditText.remove(id);
        return new TextEdit(returned, false);
    }

    /** Runs a command, marks the scene dirty, and reports a failure in the status bar. */
    private static void execute(EditorApp.EditorState state, EditorCommand command) {
        try {
            state.undoStack.execute(command);
            state.dirty = true;
            state.status = command.label();
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = e.getMessage();
        }
    }

    /** Pushes a command that is already applied (a drag or scrub), marks dirty, reports failures. */
    private static void executeApplied(EditorApp.EditorState state, EditorCommand command) {
        try {
            state.undoStack.pushApplied(command);
            state.dirty = true;
            state.status = command.label();
        } catch (IllegalStateException | IllegalArgumentException e) {
            state.status = e.getMessage();
        }
    }

    /**
     * Commits one property command: {@link UndoStack#execute}
     * when the value was typed (it still has to run),
     * {@link UndoStack#pushApplied} when it was scrubbed live.
     */
    private static void commitProperty(EditorApp.EditorState state, EditorCommand command,
                                       boolean alreadyApplied) {
        if (alreadyApplied) {
            executeApplied(state, command);
        } else {
            execute(state, command);
        }
    }
}

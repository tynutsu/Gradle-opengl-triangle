package editor;

import core.Config;
import input.ActionMap;
import input.CalibrationSession;
import input.CalibrationStore;
import input.GamepadAxis;
import input.InputAction;
import input.InputBinding;
import input.InputManager;
import input.InputProfile;
import input.InputSettings;
import input.InputSettingsStore;
import input.KeyNameProviders;
import input.ProfileStore;
import input.RemappingSession;
import input.ResponseCurve;
import ui.minimal.UiContext;
import ui.minimal.UiRect;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The Controls panel (Chapter 06 §6.6): the remapping UI
 * on the editor's ui-minimal toolkit — every action with
 * its bindings, click to rebind, a conflict dialog, profile
 * switching, the sensitivity and dead-zone settings, and
 * the calibration run. The full settings-menu Controls tab
 * is Phase 7 (Chapter 08); this panel is the Phase 5
 * remapping UI, and the same {@link RemappingSession}
 * rules drive both.
 *
 * <p>The panel is drawn over the viewport when the
 * toolbar's Controls button toggles it on. Its rect is
 * stored on the state, so clicks inside it do not also
 * pick entities or drag the gizmo behind it.
 */
public final class ControlsPanel {

    private static final int PANEL_WIDTH = 460;
    private static final int ROW_HEIGHT = 24;
    private static final float SAVE_DEBOUNCE_MILLIS = 500;

    private ControlsPanel() {
    }

    /**
     * Builds one frame of the panel. The capture is fed
     * from the input manager's raw pressed sets — but only
     * when the session was already capturing at the start
     * of this frame: the click that opened the capture
     * (on the Rebind button) must not also become the new
     * binding.
     */
    static void build(UiContext ui, EditorApp.EditorState state, UiRect viewport, float dtSeconds) {
        InputManager input = state.inputManager;
        if (input == null) {
            return;
        }
        boolean wasCapturing = state.remappingSession != null && state.remappingSession.isCapturing();
        float x = viewport.x() + 8;
        float y = viewport.y() + 8;
        float height = Math.min(viewport.height() - 16,
                40 + ROW_HEIGHT * (InputAction.values().length + 9));
        UiRect rect = new UiRect(x, y, PANEL_WIDTH, height);
        state.controlsRect = rect;
        UiRect content = ui.panel("controls", "Controls — Input", rect);
        float rowY = content.y();

        rowY = buildProfileRow(ui, state, content, rowY);
        rowY = buildSettingsRows(ui, state, content, rowY);
        rowY = buildCalibrationRow(ui, state, content, rowY, dtSeconds);
        rowY = buildActionRows(ui, state, content, rowY);
        buildConflictDialog(ui, state, content, rowY);
        ui.endPanel();

        if (wasCapturing && state.remappingSession != null) {
            feedCapture(state, input);
        }
        maybeSaveSettings(state);
    }

    /** The profile dropdown: switching applies immediately and persists the active profile. */
    private static float buildProfileRow(UiContext ui, EditorApp.EditorState state,
                                         UiRect content, float rowY) {
        InputManager input = state.inputManager;
        ui.label("Profile", content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        List<String> profiles;
        try {
            profiles = new ProfileStore(state.configDir.resolve("input-profiles")).list();
        } catch (IOException e) {
            profiles = List.of(input.settings().activeProfile());
        }
        if (profiles.isEmpty()) {
            profiles = List.of(input.settings().activeProfile());
        }
        UiContext.DropdownEdit edit = ui.dropdown("controls-profile", profiles,
                input.settings().activeProfile(),
                new UiRect(content.x() + 90, rowY, 180, UiContext.ROW_HEIGHT));
        if (edit.changed()) {
            applyProfile(state, edit.value());
        }
        ui.label(input.gamepadConnected()
                        ? "Controller: " + input.gamepadName() : "No controller",
                content.x() + 280, rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        return rowY + ROW_HEIGHT;
    }

    /** Loads a profile into the manager: its bindings and settings replace the current ones. */
    private static void applyProfile(EditorApp.EditorState state, String profileName) {
        InputManager input = state.inputManager;
        try {
            InputProfile profile = new ProfileStore(state.configDir.resolve("input-profiles"))
                    .load(profileName);
            input.actionMap().replaceWith(profile.actionMap());
            input.settings().copyFrom(profile.settings());
            input.settings().setActiveProfile(profile.name());
            InputSettingsStore.save(Config.USER_PATH, input.settings());
            state.status = "Profile '" + profile.name() + "' applied";
        } catch (IOException e) {
            state.status = "Could not load profile '" + profileName + "': " + e.getMessage();
        }
    }

    /** Sensitivity, dead zones, invert-Y, sprint toggle and the response curve. */
    private static float buildSettingsRows(UiContext ui, EditorApp.EditorState state,
                                           UiRect content, float rowY) {
        InputManager input = state.inputManager;
        InputSettings settings = input.settings();
        float sensitivity = ui.slider("controls-sensitivity", "Sensitivity",
                settings.mouseSensitivity(), InputSettings.MIN_SENSITIVITY,
                InputSettings.MAX_SENSITIVITY,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT));
        if (Float.compare(sensitivity, settings.mouseSensitivity()) != 0) {
            settings.setMouseSensitivity(sensitivity);
            state.inputSettingsDirty = true;
        }
        rowY += ROW_HEIGHT;
        float deadZone = ui.slider("controls-deadzone", "Dead zone",
                settings.deadZone(), 0, InputSettings.MAX_DEAD_ZONE,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT));
        if (Float.compare(deadZone, settings.deadZone()) != 0) {
            settings.setDeadZone(deadZone);
            state.inputSettingsDirty = true;
        }
        rowY += ROW_HEIGHT;
        float triggerDeadZone = ui.slider("controls-trigger-deadzone", "Trigger dead zone",
                settings.triggerDeadZone(), 0, InputSettings.MAX_DEAD_ZONE,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT));
        if (Float.compare(triggerDeadZone, settings.triggerDeadZone()) != 0) {
            settings.setTriggerDeadZone(triggerDeadZone);
            state.inputSettingsDirty = true;
        }
        rowY += ROW_HEIGHT;
        boolean invertY = ui.checkbox("controls-invert-y", "Invert Y",
                settings.invertY(),
                new UiRect(content.x(), rowY, 130, UiContext.ROW_HEIGHT));
        if (invertY != settings.invertY()) {
            settings.setInvertY(invertY);
            state.inputSettingsDirty = true;
        }
        boolean sprintToggle = ui.checkbox("controls-sprint-toggle", "Sprint is a toggle",
                settings.sprintToggle(),
                new UiRect(content.x() + 150, rowY, 170, UiContext.ROW_HEIGHT));
        if (sprintToggle != settings.sprintToggle()) {
            settings.setSprintToggle(sprintToggle);
            state.inputSettingsDirty = true;
        }
        rowY += ROW_HEIGHT;
        List<String> curves = List.of("linear", "power_1.5", "power_0.8");
        UiContext.DropdownEdit curve = ui.dropdown("controls-curve", curves,
                settings.responseCurve().jsonName(),
                new UiRect(content.x(), rowY, 150, UiContext.ROW_HEIGHT));
        if (curve.changed()) {
            settings.setResponseCurve(ResponseCurve.byJsonName(curve.value()));
            state.inputSettingsDirty = true;
        }
        ui.label("Response curve", content.x() + 160, rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        return rowY + ROW_HEIGHT;
    }

    /** The calibration run: 3 seconds, both sticks in a full circle. */
    private static float buildCalibrationRow(UiContext ui, EditorApp.EditorState state,
                                             UiRect content, float rowY, float dtSeconds) {
        InputManager input = state.inputManager;
        if (state.calibrationSession != null) {
            CalibrationSession session = state.calibrationSession;
            session.sample(input.leftStickRaw(), input.rightStickRaw(), dtSeconds);
            if (session.isComplete()) {
                try {
                    CalibrationStore store = new CalibrationStore(
                            state.configDir.resolve("input-calibration.json"));
                    store.put(session.result());
                    store.save();
                    state.status = "Calibrated '" + input.gamepadName() + "'"
                            + (session.result().heavilyWorn()
                            ? " — stick heavily worn, consider dead zone 0.25" : "");
                } catch (IOException e) {
                    state.status = "Could not save the calibration: " + e.getMessage();
                }
                state.calibrationSession = null;
            } else {
                ui.label(String.format(java.util.Locale.ROOT,
                                "Calibrating… %.1fs — move both sticks in a full circle",
                                session.elapsedSeconds()),
                        content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
            }
            return rowY + ROW_HEIGHT;
        }
        if (input.gamepadConnected()) {
            if (ui.button("controls-calibrate", "Calibrate controller",
                    new UiRect(content.x(), rowY, 170, UiContext.ROW_HEIGHT))) {
                state.calibrationSession = new CalibrationSession(input.gamepadGuid());
                state.status = "Calibrating — move both sticks in a full circle";
            }
            ui.label("Centre offset " + formatVec(input.leftStickRaw())
                            + " / " + formatVec(input.rightStickRaw()),
                    content.x() + 180, rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        } else {
            ui.label("No controller — plug one in to calibrate",
                    content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
        }
        return rowY + ROW_HEIGHT;
    }

    private static String formatVec(input.Vec2 value) {
        return String.format(java.util.Locale.ROOT, "(%.2f, %.2f)", value.x(), value.y());
    }

    /** One row per action: name, bindings, Rebind — or the capture prompt while capturing. */
    private static float buildActionRows(UiContext ui, EditorApp.EditorState state,
                                         UiRect content, float rowY) {
        InputManager input = state.inputManager;
        RemappingSession session = state.remappingSession;
        for (InputAction action : InputAction.values()) {
            ui.label(action.displayName(), content.x(), rowY + 4,
                    UiContext.TEXT_SIZE, UiContext.TEXT);
            if (session != null && session.capturing() == action) {
                ui.label("Press a key or button… (Esc to cancel)",
                        content.x() + 150, rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
            } else {
                String bindings = describeBindings(input.actionMap(), action);
                int colour = input.actionMap().isUnbound(action) ? 0xFFFF5555 : UiContext.TEXT_DIM;
                ui.label(bindings, content.x() + 150, rowY + 4, UiContext.TEXT_SIZE, colour);
                if (ui.button("rebind-" + action.id(), "Rebind",
                        new UiRect(content.right() - 70, rowY, 70, UiContext.ROW_HEIGHT))) {
                    if (session != null) {
                        session.start(action);
                    }
                }
            }
            rowY += ROW_HEIGHT;
        }
        return rowY;
    }

    private static String describeBindings(ActionMap map, InputAction action) {
        List<InputBinding> bindings = map.bindingsFor(action);
        if (bindings.isEmpty()) {
            return "Unbound";
        }
        List<String> labels = new ArrayList<>();
        for (InputBinding binding : bindings) {
            labels.add(binding.describe(KeyNameProviders.glfw()));
        }
        return String.join(" / ", labels);
    }

    /** The conflict dialog: Swap exchanges the bindings, Replace unbinds the other action. */
    private static void buildConflictDialog(UiContext ui, EditorApp.EditorState state,
                                            UiRect content, float rowY) {
        RemappingSession session = state.remappingSession;
        if (session == null || session.pendingConflict() == null) {
            return;
        }
        ActionMap.Conflict conflict = session.pendingConflict();
        String label = conflict.binding().describe(KeyNameProviders.glfw())
                + " is already bound to " + conflict.otherAction().displayName() + ".";
        ui.label(label, content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        float x = content.x();
        if (ui.button("conflict-swap", "Swap", new UiRect(x, rowY + ROW_HEIGHT, 70, UiContext.ROW_HEIGHT))) {
            session.resolve(RemappingSession.Resolution.SWAP);
            state.status = "Bindings swapped";
        }
        x += 76;
        if (ui.button("conflict-replace", "Replace", new UiRect(x, rowY + ROW_HEIGHT, 80, UiContext.ROW_HEIGHT))) {
            session.resolve(RemappingSession.Resolution.REPLACE);
            state.status = "Binding replaced — " + conflict.otherAction().displayName() + " is now unbound";
        }
        x += 86;
        if (ui.button("conflict-cancel", "Cancel", new UiRect(x, rowY + ROW_HEIGHT, 70, UiContext.ROW_HEIGHT))) {
            session.resolve(RemappingSession.Resolution.CANCEL);
        }
    }

    /** Feeds this frame's raw input into the capture in progress. */
    private static void feedCapture(EditorApp.EditorState state, InputManager input) {
        RemappingSession session = state.remappingSession;
        if (session == null || !session.isCapturing()) {
            return;
        }
        for (int key : input.rawKeysPressed()) {
            if (session.captureKey(key) != RemappingSession.Outcome.IGNORED) {
                return;
            }
        }
        for (int button : input.rawMouseButtonsPressed()) {
            if (session.captureMouseButton(button) != RemappingSession.Outcome.IGNORED) {
                return;
            }
        }
        for (input.GamepadButton button : input.rawGamepadButtonsPressed()) {
            if (session.captureGamepadButton(button) != RemappingSession.Outcome.IGNORED) {
                return;
            }
        }
        // Mouse movement and stick movement are axis captures, for the look action.
        if (session.capturing() == InputAction.LOOK) {
            input.Vec2 mouse = input.rawMouseDelta();
            if (Math.abs(mouse.x()) > 8) {
                session.captureMouseAxis(InputBinding.MouseAxisBinding.Axis.X);
            } else if (Math.abs(mouse.y()) > 8) {
                session.captureMouseAxis(InputBinding.MouseAxisBinding.Axis.Y);
            }
            input.Vec2 right = input.rightStickRaw();
            if (Math.abs(right.x()) > 0.5f) {
                session.captureGamepadAxis(GamepadAxis.RIGHT_X);
            } else if (Math.abs(right.y()) > 0.5f) {
                session.captureGamepadAxis(GamepadAxis.RIGHT_Y);
            }
        }
    }

    /** Persists changed settings, debounced so a slider drag does not write the file every frame. */
    private static void maybeSaveSettings(EditorApp.EditorState state) {
        if (!state.inputSettingsDirty) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - state.lastInputSettingsSaveMillis < SAVE_DEBOUNCE_MILLIS) {
            return;
        }
        try {
            InputSettingsStore.save(Config.USER_PATH, state.inputManager.settings());
            state.inputSettingsDirty = false;
            state.lastInputSettingsSaveMillis = now;
        } catch (IOException e) {
            state.status = "Could not save input settings: " + e.getMessage();
            state.inputSettingsDirty = false;
        }
    }
}

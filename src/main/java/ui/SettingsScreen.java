package ui;

import java.io.IOException;
import java.util.List;

import audio.AudioBus;
import audio.AudioSettings;
import input.ActionMap;
import input.GamepadAxis;
import input.InputAction;
import input.InputBinding;
import input.InputManager;
import input.InputSettings;
import input.KeyNameProviders;
import input.RemappingSession;
import input.ResponseCurve;
import video.DisplayModeChangeSession;
import video.VideoSettings;

/**
 * The settings screen (Chapter 08 §8.1): Video / Audio /
 * Controls / Language tabs, all from the six-widget set —
 * the tab row is a segmented toggle-button row, the same
 * control the editor toolbar uses for gizmo modes.
 *
 * <p>Video edits a working copy and applies on Apply (a
 * display-mode or resolution change starts the 15-second
 * keep/revert session, Chapter 07 §7.4); audio, controls
 * and language apply immediately to the real settings
 * objects, the same write-through the editor's Controls
 * panel uses. The screen never owns a parallel copy of a
 * setting — the draft is the one exception, and Apply copies
 * it back into the real {@link VideoSettings}.
 */
public final class SettingsScreen {

    /** Which tab is showing. */
    public enum Tab {
        VIDEO, AUDIO, CONTROLS, LANGUAGE
    }

    /** What the screen needs from the game, called back on the game's thread. */
    public interface Callbacks {
        /** Apply (and persist) the given video settings; starts the display-mode session when needed. */
        void applyVideo(VideoSettings settings);

        /** An audio value changed; persist (debounced by the game). */
        void audioChanged();

        /** An input value or binding changed; persist (debounced by the game). */
        void inputChanged();

        /** The language changed; persist the UI settings. */
        void languageChanged(String languageTag);

        /** A no-op implementation, for tests and previews that never apply. */
        static Callbacks noOp() {
            return new Callbacks() {
                @Override
                public void applyVideo(VideoSettings settings) {
                }

                @Override
                public void audioChanged() {
                }

                @Override
                public void inputChanged() {
                }

                @Override
                public void languageChanged(String languageTag) {
                }
            };
        }
    }

    /** Everything the screen reads or mutates. Null input means "no remapping here". */
    public record Dependencies(VideoSettings video, AudioSettings audio, InputManager input,
                               RemappingSession remappingSession, I18n i18n,
                               DisplayModeChangeSession displayModeSession,
                               Callbacks callbacks) {
    }

    private static final List<String> RESOLUTIONS =
            List.of("1280x720", "1920x1080", "2560x1440", "3840x2160");
    private static final String CUSTOM_RESOLUTION = "Custom";
    private static final List<String> FPS_CAPS = List.of("30", "60", "120", "144", "Unlimited");
    private static final List<String> MSAA = List.of("0", "2", "4", "8");
    private static final List<String> SHADOW_MAPS = List.of("512", "1024", "2048", "4096");

    private Tab tab = Tab.VIDEO;
    private VideoSettings draft;
    private VideoSettings draftSource;
    private String widthText = "";
    private String heightText = "";
    private String statusMessage;

    /** Which tab is showing (tests set it to reach a tab without clicking). */
    public Tab tab() {
        return tab;
    }

    /** Shows the given tab. */
    public void setTab(Tab tab) {
        this.tab = tab == null ? Tab.VIDEO : tab;
    }

    /**
     * Builds one settings frame. Returns {@link MenuAction#BACK}
     * when the player leaves the screen, {@link MenuAction#NONE}
     * otherwise. {@code dtSeconds} drives the display-mode
     * countdown when one is running.
     */
    public MenuAction build(UiContext ui, Dependencies deps, float width, float height, float dtSeconds) {
        if (deps == null || deps.video() == null || deps.audio() == null || deps.i18n() == null) {
            throw new IllegalArgumentException("A settings screen needs video, audio and i18n");
        }
        ensureDraft(deps);
        I18n i18n = deps.i18n();
        float panelWidth = 660;
        float panelHeight = Math.min(640, height - 40);
        float x = (width - panelWidth) / 2;
        float y = (height - panelHeight) / 2;
        UiRect content = ui.panel("settings", i18n.tr("settings.title"),
                new UiRect(x, y, panelWidth, panelHeight));
        float rowY = buildTabRow(ui, i18n, content);
        rowY += 8;
        switch (tab) {
            case VIDEO -> rowY = buildVideoTab(ui, deps, content, rowY);
            case AUDIO -> rowY = buildAudioTab(ui, deps, content, rowY);
            case CONTROLS -> rowY = buildControlsTab(ui, deps, content, rowY, dtSeconds);
            case LANGUAGE -> rowY = buildLanguageTab(ui, deps, content, rowY);
        }
        // The display-mode countdown, when one is running.
        if (deps.displayModeSession() != null && !deps.displayModeSession().isDone()) {
            rowY = buildDisplayModeCountdown(ui, deps, content, rowY, dtSeconds);
        }
        float bottomY = content.y() + content.height() - UiContext.ROW_HEIGHT;
        if (ui.button("settings-back", i18n.tr("settings.back"),
                new UiRect(content.x(), bottomY, 120, UiContext.ROW_HEIGHT))) {
            ui.endPanel();
            return MenuAction.BACK;
        }
        if (tab == Tab.VIDEO && ui.accentButton("settings-apply", i18n.tr("settings.apply"),
                new UiRect(content.right() - 120, bottomY, 120, UiContext.ROW_HEIGHT))) {
            applyVideo(ui, deps);
        }
        if (statusMessage != null) {
            ui.label(statusMessage, content.x() + 140, bottomY + 4,
                    UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
        }
        ui.endPanel();
        return MenuAction.NONE;
    }

    /** The tab row: a segmented toggle-button group. */
    private float buildTabRow(UiContext ui, I18n i18n, UiRect content) {
        float x = content.x();
        float buttonWidth = 120;
        for (Tab candidate : Tab.values()) {
            String label = switch (candidate) {
                case VIDEO -> i18n.tr("settings.video");
                case AUDIO -> i18n.tr("settings.audio");
                case CONTROLS -> i18n.tr("settings.controls");
                case LANGUAGE -> i18n.tr("settings.language");
            };
            if (ui.toggleButton("settings-tab-" + candidate.name().toLowerCase(), label,
                    new UiRect(x, content.y(), buttonWidth, UiContext.ROW_HEIGHT), tab == candidate)) {
                tab = candidate;
            }
            x += buttonWidth + 8;
        }
        return content.y() + UiContext.ROW_HEIGHT;
    }

    /** The video tab, over the working copy. */
    private float buildVideoTab(UiContext ui, Dependencies deps, UiRect content, float rowY) {
        I18n i18n = deps.i18n();
        VideoSettings video = draft;
        List<String> presets = List.of("LOW", "MEDIUM", "HIGH", "ULTRA", "CUSTOM");
        String preset = video.computedPreset().name();
        UiContext.DropdownEdit presetEdit = ui.dropdown("settings-preset", presets, preset,
                new UiRect(content.x() + 170, rowY, 150, UiContext.ROW_HEIGHT));
        ui.label(i18n.tr("settings.preset"), content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        if (presetEdit.changed() && !"CUSTOM".equals(presetEdit.value())) {
            video.applyPreset(VideoSettings.QualityPreset.valueOf(presetEdit.value()));
            syncResolutionTexts();
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        String resolution = RESOLUTIONS.contains(video.width() + "x" + video.height())
                ? video.width() + "x" + video.height() : CUSTOM_RESOLUTION;
        List<String> resolutionOptions = new java.util.ArrayList<>(RESOLUTIONS);
        resolutionOptions.add(CUSTOM_RESOLUTION);
        UiContext.DropdownEdit resolutionEdit = ui.dropdown("settings-resolution", resolutionOptions,
                resolution, new UiRect(content.x() + 170, rowY, 150, UiContext.ROW_HEIGHT));
        ui.label(i18n.tr("settings.resolution"), content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        if (resolutionEdit.changed() && !CUSTOM_RESOLUTION.equals(resolutionEdit.value())) {
            String[] parts = resolutionEdit.value().split("x");
            video.setWidth(Integer.parseInt(parts[0]));
            video.setHeight(Integer.parseInt(parts[1]));
            syncResolutionTexts();
        }
        widthText = ui.textField("settings-width", widthText, "W",
                new UiRect(content.x() + 330, rowY, 80, UiContext.ROW_HEIGHT));
        heightText = ui.textField("settings-height", heightText, "H",
                new UiRect(content.x() + 420, rowY, 80, UiContext.ROW_HEIGHT));
        rowY += UiContext.ROW_HEIGHT + 4;
        List<String> modes = List.of("WINDOWED", "FULLSCREEN", "BORDERLESS");
        List<String> modeLabels = List.of(i18n.tr("settings.windowed"), i18n.tr("settings.fullscreen"),
                i18n.tr("settings.borderless"));
        UiContext.DropdownEdit modeEdit = ui.dropdown("settings-display-mode", modeLabels,
                modeLabels.get(video.displayMode().ordinal()),
                new UiRect(content.x() + 170, rowY, 150, UiContext.ROW_HEIGHT));
        ui.label(i18n.tr("settings.display_mode"), content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        if (modeEdit.changed()) {
            video.setDisplayMode(VideoSettings.DisplayMode.values()[modeLabels.indexOf(modeEdit.value())]);
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        boolean vsync = ui.toggle("settings-vsync", i18n.tr("settings.vsync"), video.vsync(),
                new UiRect(content.x(), rowY, 200, UiContext.ROW_HEIGHT));
        video.setVsync(vsync);
        boolean bloom = ui.toggle("settings-bloom", i18n.tr("settings.bloom"), video.bloom(),
                new UiRect(content.x() + 260, rowY, 200, UiContext.ROW_HEIGHT));
        video.setBloom(bloom);
        rowY += UiContext.ROW_HEIGHT + 4;
        boolean shadows = ui.toggle("settings-shadows", i18n.tr("settings.shadows"), video.shadows(),
                new UiRect(content.x(), rowY, 200, UiContext.ROW_HEIGHT));
        video.setShadows(shadows);
        boolean fxaa = ui.toggle("settings-fxaa", "FXAA", video.fxaa(),
                new UiRect(content.x() + 260, rowY, 200, UiContext.ROW_HEIGHT));
        video.setFxaa(fxaa);
        rowY += UiContext.ROW_HEIGHT + 4;
        String fpsCap = video.fpsCap() == 0 ? "Unlimited" : String.valueOf(video.fpsCap());
        UiContext.DropdownEdit fpsEdit = ui.dropdown("settings-fps-cap", FPS_CAPS, fpsCap,
                new UiRect(content.x() + 170, rowY, 150, UiContext.ROW_HEIGHT));
        ui.label(i18n.tr("settings.fps_cap"), content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        if (fpsEdit.changed()) {
            video.setFpsCap("Unlimited".equals(fpsEdit.value()) ? 0 : Integer.parseInt(fpsEdit.value()));
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        UiContext.DropdownEdit msaaEdit = ui.dropdown("settings-msaa", MSAA,
                String.valueOf(video.msaaSamples()),
                new UiRect(content.x() + 170, rowY, 150, UiContext.ROW_HEIGHT));
        ui.label("MSAA", content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        if (msaaEdit.changed()) {
            video.setMsaaSamples(Integer.parseInt(msaaEdit.value()));
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        UiContext.DropdownEdit shadowEdit = ui.dropdown("settings-shadow-map", SHADOW_MAPS,
                String.valueOf(video.shadowMapSize()),
                new UiRect(content.x() + 170, rowY, 150, UiContext.ROW_HEIGHT));
        ui.label(i18n.tr("settings.shadows") + " map", content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        if (shadowEdit.changed()) {
            video.setShadowMapSize(Integer.parseInt(shadowEdit.value()));
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        float brightness = ui.slider("settings-brightness", i18n.tr("settings.brightness"),
                video.brightness(), VideoSettings.MIN_BRIGHTNESS, VideoSettings.MAX_BRIGHTNESS,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), "");
        video.setBrightness(brightness);
        rowY += UiContext.ROW_HEIGHT + 4;
        float fov = ui.slider("settings-fov", i18n.tr("settings.field_of_view"),
                video.fieldOfView(), VideoSettings.MIN_FIELD_OF_VIEW, VideoSettings.MAX_FIELD_OF_VIEW,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), "");
        video.setFieldOfView(fov);
        rowY += UiContext.ROW_HEIGHT + 4;
        float renderScale = ui.slider("settings-render-scale", i18n.tr("settings.render_scale"),
                video.renderScale(), VideoSettings.MIN_RENDER_SCALE, VideoSettings.MAX_RENDER_SCALE,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), "");
        video.setRenderScale(renderScale);
        rowY += UiContext.ROW_HEIGHT + 4;
        float viewDistance = ui.slider("settings-view-distance", "View distance",
                video.viewDistance(), VideoSettings.MIN_VIEW_DISTANCE, VideoSettings.MAX_VIEW_DISTANCE,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), " m");
        video.setViewDistance(Math.round(viewDistance));
        rowY += UiContext.ROW_HEIGHT + 4;
        float fog = ui.slider("settings-fog", "Fog",
                video.fogDensity(), VideoSettings.MIN_FOG_DENSITY, VideoSettings.MAX_FOG_DENSITY,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), "");
        video.setFogDensity(fog);
        return rowY;
    }

    /** The audio tab, over the live settings object (write-through, as in Issue 14). */
    private float buildAudioTab(UiContext ui, Dependencies deps, UiRect content, float rowY) {
        I18n i18n = deps.i18n();
        AudioSettings audio = deps.audio();
        rowY = audioSlider(ui, deps, i18n.tr("settings.master"), AudioBus.MASTER, audio, content, rowY);
        rowY = audioSlider(ui, deps, i18n.tr("settings.music"), AudioBus.MUSIC, audio, content, rowY);
        rowY = audioSlider(ui, deps, i18n.tr("settings.sfx"), AudioBus.SFX, audio, content, rowY);
        rowY = audioSlider(ui, deps, i18n.tr("settings.ambient"), AudioBus.AMBIENT, audio, content, rowY);
        rowY = audioSlider(ui, deps, i18n.tr("settings.voice"), AudioBus.VOICE, audio, content, rowY);
        boolean muted = ui.toggle("settings-muted", i18n.tr("settings.muted"), audio.muted(),
                new UiRect(content.x(), rowY, 200, UiContext.ROW_HEIGHT));
        if (muted != audio.muted()) {
            audio.setMuted(muted);
            deps.callbacks().audioChanged();
        }
        boolean doppler = ui.toggle("settings-doppler", "Doppler", audio.doppler(),
                new UiRect(content.x() + 260, rowY, 200, UiContext.ROW_HEIGHT));
        if (doppler != audio.doppler()) {
            audio.setDoppler(doppler);
            deps.callbacks().audioChanged();
        }
        return rowY + UiContext.ROW_HEIGHT + 4;
    }

    private float audioSlider(UiContext ui, Dependencies deps, String label, AudioBus bus,
                              AudioSettings audio, UiRect content, float rowY) {
        float percent = ui.slider("settings-audio-" + bus.name().toLowerCase(),
                label, audio.volumeFor(bus) * 100, 0, 100,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), "%");
        float volume = percent / 100;
        if (Float.compare(volume, audio.volumeFor(bus)) != 0) {
            audio.setVolumeFor(bus, volume);
            deps.callbacks().audioChanged();
        }
        return rowY + UiContext.ROW_HEIGHT + 4;
    }

    /** The controls tab: sensitivity, dead zones, and the remapping rows (same rules as the editor panel). */
    private float buildControlsTab(UiContext ui, Dependencies deps, UiRect content, float rowY,
                                   float dtSeconds) {
        I18n i18n = deps.i18n();
        InputManager input = deps.input();
        if (input == null) {
            ui.label(i18n.tr("settings.no_input"), content.x(), rowY + 4,
                    UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
            return rowY + UiContext.ROW_HEIGHT;
        }
        InputSettings settings = input.settings();
        float sensitivity = ui.slider("settings-sensitivity", "Sensitivity",
                settings.mouseSensitivity(), InputSettings.MIN_SENSITIVITY, InputSettings.MAX_SENSITIVITY,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), "");
        if (Float.compare(sensitivity, settings.mouseSensitivity()) != 0) {
            settings.setMouseSensitivity(sensitivity);
            deps.callbacks().inputChanged();
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        float deadZone = ui.slider("settings-deadzone", "Dead zone",
                settings.deadZone(), 0, InputSettings.MAX_DEAD_ZONE,
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT), "");
        if (Float.compare(deadZone, settings.deadZone()) != 0) {
            settings.setDeadZone(deadZone);
            deps.callbacks().inputChanged();
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        boolean invertY = ui.toggle("settings-invert-y", "Invert Y", settings.invertY(),
                new UiRect(content.x(), rowY, 200, UiContext.ROW_HEIGHT));
        if (invertY != settings.invertY()) {
            settings.setInvertY(invertY);
            deps.callbacks().inputChanged();
        }
        boolean sprintToggle = ui.toggle("settings-sprint-toggle", "Sprint is a toggle",
                settings.sprintToggle(), new UiRect(content.x() + 260, rowY, 200, UiContext.ROW_HEIGHT));
        if (sprintToggle != settings.sprintToggle()) {
            settings.setSprintToggle(sprintToggle);
            deps.callbacks().inputChanged();
        }
        rowY += UiContext.ROW_HEIGHT + 4;
        boolean wasCapturing = deps.remappingSession() != null && deps.remappingSession().isCapturing();
        RemappingSession session = deps.remappingSession();
        for (InputAction action : InputAction.values()) {
            ui.label(action.displayName(), content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
            if (session != null && session.capturing() == action) {
                ui.label(i18n.tr("settings.press_key"), content.x() + 170, rowY + 4,
                        UiContext.TEXT_SIZE, UiContext.TEXT_DIM);
            } else {
                String bindings = describeBindings(input.actionMap(), action);
                int colour = input.actionMap().isUnbound(action) ? 0xFFFF5555 : UiContext.TEXT_DIM;
                ui.label(bindings, content.x() + 170, rowY + 4, UiContext.TEXT_SIZE, colour);
                if (ui.button("settings-rebind-" + action.id(), i18n.tr("settings.rebind"),
                        new UiRect(content.right() - 90, rowY, 90, UiContext.ROW_HEIGHT))) {
                    if (session != null) {
                        session.start(action);
                    }
                }
            }
            rowY += UiContext.ROW_HEIGHT;
        }
        if (session != null && session.pendingConflict() != null) {
            rowY = buildConflictDialog(ui, deps, content, rowY);
        }
        if (wasCapturing && session != null) {
            feedCapture(session, input);
        }
        return rowY;
    }

    /** The conflict dialog: Swap exchanges the bindings, Replace unbinds the other action. */
    private float buildConflictDialog(UiContext ui, Dependencies deps, UiRect content, float rowY) {
        RemappingSession session = deps.remappingSession();
        ActionMap.Conflict conflict = session.pendingConflict();
        String label = conflict.binding().describe(KeyNameProviders.glfw())
                + " is already bound to " + conflict.otherAction().displayName() + ".";
        ui.label(label, content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        float x = content.x();
        if (ui.button("settings-conflict-swap", "Swap",
                new UiRect(x, rowY + UiContext.ROW_HEIGHT, 70, UiContext.ROW_HEIGHT))) {
            session.resolve(RemappingSession.Resolution.SWAP);
            deps.callbacks().inputChanged();
        }
        x += 76;
        if (ui.button("settings-conflict-replace", "Replace",
                new UiRect(x, rowY + UiContext.ROW_HEIGHT, 80, UiContext.ROW_HEIGHT))) {
            session.resolve(RemappingSession.Resolution.REPLACE);
            deps.callbacks().inputChanged();
        }
        x += 86;
        if (ui.button("settings-conflict-cancel", "Cancel",
                new UiRect(x, rowY + UiContext.ROW_HEIGHT, 70, UiContext.ROW_HEIGHT))) {
            session.resolve(RemappingSession.Resolution.CANCEL);
        }
        return rowY + 2 * UiContext.ROW_HEIGHT;
    }

    /** The language tab: English / Română, applied immediately. */
    private float buildLanguageTab(UiContext ui, Dependencies deps, UiRect content, float rowY) {
        I18n i18n = deps.i18n();
        if (ui.toggleButton("settings-lang-en", i18n.tr("settings.language_english"),
                new UiRect(content.x(), rowY, 150, UiContext.ROW_HEIGHT),
                I18n.ENGLISH.equals(i18n.language()))) {
            i18n.setLanguage(I18n.ENGLISH);
            deps.callbacks().languageChanged(I18n.ENGLISH);
        }
        if (ui.toggleButton("settings-lang-ro", i18n.tr("settings.language_romanian"),
                new UiRect(content.x() + 160, rowY, 150, UiContext.ROW_HEIGHT),
                I18n.ROMANIAN.equals(i18n.language()))) {
            i18n.setLanguage(I18n.ROMANIAN);
            deps.callbacks().languageChanged(I18n.ROMANIAN);
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        ui.label(i18n.tr("settings.language_note"), content.x(), rowY,
                UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
        return rowY + UiContext.ROW_HEIGHT;
    }

    /** The display-mode keep/revert countdown (Chapter 07 §7.4). */
    private float buildDisplayModeCountdown(UiContext ui, Dependencies deps, UiRect content,
                                            float rowY, float dtSeconds) {
        DisplayModeChangeSession session = deps.displayModeSession();
        try {
            if (session.update()) {
                // Timed out: the session reverted the file; the
                // live settings follow the old mode.
                draft.copyFrom(session.oldSettings());
                deps.callbacks().applyVideo(session.oldSettings());
                statusMessage = deps.i18n().tr("settings.saved");
                return rowY;
            }
        } catch (IOException e) {
            statusMessage = "Could not confirm the display mode: " + e.getMessage();
            return rowY;
        }
        String label = "Keep this display mode? " + session.remainingSeconds() + "s";
        ui.label(label, content.x(), rowY + 4, UiContext.TEXT_SIZE, UiContext.TEXT);
        if (ui.button("settings-display-keep", "Keep",
                new UiRect(content.right() - 160, rowY, 70, UiContext.ROW_HEIGHT))) {
            try {
                session.confirm();
            } catch (IOException e) {
                statusMessage = "Could not confirm the display mode: " + e.getMessage();
            }
        }
        if (ui.button("settings-display-revert", "Revert",
                new UiRect(content.right() - 80, rowY, 70, UiContext.ROW_HEIGHT))) {
            try {
                session.revert();
                draft.copyFrom(session.oldSettings());
                deps.callbacks().applyVideo(session.oldSettings());
            } catch (IOException e) {
                statusMessage = "Could not revert the display mode: " + e.getMessage();
            }
        }
        return rowY + UiContext.ROW_HEIGHT + 4;
    }

    /** Applies the video draft: parses the custom resolution, copies back, and calls the game. */
    private void applyVideo(UiContext ui, Dependencies deps) {
        try {
            int width = Integer.parseInt(widthText.trim());
            int height = Integer.parseInt(heightText.trim());
            draft.setWidth(width);
            draft.setHeight(height);
        } catch (NumberFormatException e) {
            statusMessage = "Resolution must be two numbers, e.g. 1920x1080";
            return;
        }
        deps.video().copyFrom(draft);
        deps.callbacks().applyVideo(deps.video());
        statusMessage = deps.i18n().tr("settings.saved");
    }

    private void ensureDraft(Dependencies deps) {
        if (draft == null || draftSource != deps.video()) {
            draft = new VideoSettings(deps.video());
            draftSource = deps.video();
            syncResolutionTexts();
        }
    }

    private void syncResolutionTexts() {
        if (draft != null) {
            widthText = String.valueOf(draft.width());
            heightText = String.valueOf(draft.height());
        }
    }

    private static String describeBindings(ActionMap map, InputAction action) {
        List<InputBinding> bindings = map.bindingsFor(action);
        if (bindings.isEmpty()) {
            return "Unbound";
        }
        List<String> labels = new java.util.ArrayList<>();
        for (InputBinding binding : bindings) {
            labels.add(binding.describe(KeyNameProviders.glfw()));
        }
        return String.join(" / ", labels);
    }

    /**
     * Feeds this frame's raw input into the capture in progress
     * — the same rule as the editor's Controls panel: only when
     * the session was already capturing at the start of the
     * frame, so the click that opened the capture does not
     * become the new binding.
     */
    private static void feedCapture(RemappingSession session, InputManager input) {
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
}

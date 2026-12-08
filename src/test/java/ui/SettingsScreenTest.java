package ui;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import audio.AudioSettings;
import input.ActionMap;
import input.CalibrationStore;
import input.FakeInputSource;
import input.InputAction;
import input.InputManager;
import input.InputSettings;
import input.KeyNameProviders;
import input.RemappingSession;
import video.DisplayModeChangeSession;
import video.VideoSettings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the settings screen — tabs, the video draft
 * + Apply, the audio write-through, the language switch and
 * the remapping rows, headless with scripted input.
 */
@Tag("unit")
class SettingsScreenTest {

    private static UiInput idle() {
        return new UiInput(0, 0, false, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput clickAt(float x, float y) {
        return new UiInput(x, y, true, true, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput releaseAt(float x, float y) {
        return new UiInput(x, y, false, false, true, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static SettingsScreen.Dependencies deps(VideoSettings video, AudioSettings audio,
                                                    InputManager input, I18n i18n,
                                                    SettingsScreen.Callbacks callbacks) {
        return new SettingsScreen.Dependencies(video, audio, input,
                input == null ? null : new RemappingSession(input.actionMap()),
                i18n, null, callbacks);
    }

    private static SettingsScreen.Callbacks countingCallbacks(AtomicInteger videoApplies,
                                                              AtomicReference<String> language) {
        return new SettingsScreen.Callbacks() {
            @Override
            public void applyVideo(VideoSettings settings) {
                videoApplies.incrementAndGet();
            }

            @Override
            public void audioChanged() {
            }

            @Override
            public void inputChanged() {
            }

            @Override
            public void languageChanged(String languageTag) {
                language.set(languageTag);
            }
        };
    }

    @Test
    void languageTabSwitchesToRomanian() {
        SettingsScreen screen = new SettingsScreen();
        screen.setTab(SettingsScreen.Tab.LANGUAGE);
        I18n i18n = new I18n();
        AtomicReference<String> language = new AtomicReference<>("");
        AtomicInteger videoApplies = new AtomicInteger();
        SettingsScreen.Dependencies dependencies = deps(new VideoSettings(), new AudioSettings(),
                null, i18n, countingCallbacks(videoApplies, language));
        UiContext ui = new UiContext();

        // The Română toggle: second language button, at content (478, 104).
        ui.beginFrame(clickAt(550, 116));
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();
        ui.beginFrame(releaseAt(550, 116));
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();

        assertEquals("ro", i18n.language());
        assertEquals("ro", language.get());
        assertEquals("Joacă", i18n.tr("menu.play"));
    }

    @Test
    void audioMuteToggleAppliesImmediately() {
        SettingsScreen screen = new SettingsScreen();
        screen.setTab(SettingsScreen.Tab.AUDIO);
        I18n i18n = new I18n();
        AudioSettings audio = new AudioSettings();
        SettingsScreen.Dependencies dependencies = deps(new VideoSettings(), audio,
                null, i18n, countingCallbacks(new AtomicInteger(), new AtomicReference<>()));
        UiContext ui = new UiContext();

        // Mute toggle: after five sliders, at content (318, 244).
        ui.beginFrame(clickAt(350, 256));
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();
        ui.beginFrame(releaseAt(350, 256));
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();

        assertTrue(audio.muted());
    }

    @Test
    void videoApplyCallsBackWithTheLiveSettings() {
        SettingsScreen screen = new SettingsScreen();
        screen.setTab(SettingsScreen.Tab.VIDEO);
        I18n i18n = new I18n();
        VideoSettings video = new VideoSettings();
        AtomicInteger videoApplies = new AtomicInteger();
        AtomicReference<VideoSettings> applied = new AtomicReference<>();
        SettingsScreen.Callbacks callbacks = new SettingsScreen.Callbacks() {
            @Override
            public void applyVideo(VideoSettings settings) {
                videoApplies.incrementAndGet();
                applied.set(settings);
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
        SettingsScreen.Dependencies dependencies =
                new SettingsScreen.Dependencies(video, new AudioSettings(), null, null,
                        i18n, null, callbacks);
        UiContext ui = new UiContext();

        // Apply button: bottom-right of the panel (842, 660).
        ui.beginFrame(clickAt(900, 660));
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();
        ui.beginFrame(releaseAt(900, 660));
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();

        assertEquals(1, videoApplies.get());
        assertTrue(applied.get() == video, "Apply copies the draft back into the live settings");
    }

    @Test
    void backButtonLeavesTheScreen() {
        SettingsScreen screen = new SettingsScreen();
        I18n i18n = new I18n();
        SettingsScreen.Dependencies dependencies = deps(new VideoSettings(), new AudioSettings(),
                null, i18n, countingCallbacks(new AtomicInteger(), new AtomicReference<>()));
        UiContext ui = new UiContext();

        ui.beginFrame(clickAt(350, 660));
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();
        ui.beginFrame(releaseAt(350, 660));
        MenuAction action = screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        ui.endFrame();
        assertEquals(MenuAction.BACK, action);
    }

    @Test
    void controlsTabWithoutAnInputManagerSaysSo() {
        SettingsScreen screen = new SettingsScreen();
        screen.setTab(SettingsScreen.Tab.CONTROLS);
        I18n i18n = new I18n();
        SettingsScreen.Dependencies dependencies = deps(new VideoSettings(), new AudioSettings(),
                null, i18n, countingCallbacks(new AtomicInteger(), new AtomicReference<>()));
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        UiDrawList list = ui.endFrame();
        List<String> texts = list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Text)
                .map(c -> ((UiDrawList.Text) c).text())
                .toList();
        assertTrue(texts.stream().anyMatch(t -> t.contains("No input manager")), "texts: " + texts);
    }

    @Test
    void controlsTabListsEveryAction() {
        ActionMap map = ActionMap.load(Paths.get("config", "default-bindings.json"));
        InputManager input = new InputManager(new FakeInputSource(), map,
                new InputSettings(), new CalibrationStore(
                        Path.of("config", "input-calibration.json")),
                KeyNameProviders.qwerty());
        SettingsScreen screen = new SettingsScreen();
        screen.setTab(SettingsScreen.Tab.CONTROLS);
        I18n i18n = new I18n();
        SettingsScreen.Dependencies dependencies = deps(new VideoSettings(), new AudioSettings(),
                input, i18n, countingCallbacks(new AtomicInteger(), new AtomicReference<>()));
        UiContext ui = new UiContext();
        ui.beginFrame(idle());
        screen.build(ui, dependencies, 1280, 720, 1 / 60f);
        UiDrawList list = ui.endFrame();
        List<String> texts = list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Text)
                .map(c -> ((UiDrawList.Text) c).text())
                .toList();
        for (InputAction action : InputAction.values()) {
            assertTrue(texts.contains(action.displayName()), "missing action row: " + action);
        }
    }
}

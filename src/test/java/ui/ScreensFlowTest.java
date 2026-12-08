package ui;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import audio.AudioSettings;
import video.VideoSettings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the whole menu → game → pause → settings →
 * resume → win flow, driven keyboard-only through the real
 * screens and the focus model — the acceptance flow of
 * Issue 17, headless. (Gamepad-only is the same flow with
 * {@link UiNav} edges; {@link UiFocusTest} covers those.)
 */
@Tag("unit")
class ScreensFlowTest {

    private static UiInput idle() {
        return new UiInput(0, 0, false, false, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput key(String... pressed) {
        return new UiInput(0, 0, false, false, false, false, false, 0,
                Set.of(), Set.of(pressed), "", false, false);
    }

    private static UiInput clickAt(float x, float y) {
        return new UiInput(x, y, true, true, false, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    private static UiInput releaseAt(float x, float y) {
        return new UiInput(x, y, false, false, true, false, false, 0,
                Set.of(), Set.of(), "", false, false);
    }

    /** Presses Down {@code times} then Enter, through the given screen builder. */
    private interface ScreenBuilder {
        MenuAction build();
    }

    private static MenuAction chooseByKeyboard(UiContext ui, int downs, ScreenBuilder builder) {
        // Frame 1: register the focus order.
        ui.beginFrame(idle());
        MenuAction action = builder.build();
        ui.endFrame();
        for (int down = 0; down < downs; down++) {
            ui.beginFrame(key("DOWN"));
            action = builder.build();
            ui.endFrame();
        }
        ui.beginFrame(key("ENTER"));
        action = builder.build();
        ui.endFrame();
        return action;
    }

    @Test
    void menuToGameToPauseToSettingsToResumeToWinKeyboardOnly() {
        UiContext ui = new UiContext();
        I18n i18n = new I18n();
        ScreenManager screens = new ScreenManager(ScreenManager.Screen.MAIN_MENU);
        GameSession session = new GameSession();

        // Menu → Play: Down focuses Play (the first button), Enter starts the game.
        MenuAction action = chooseByKeyboard(ui, 1,
                () -> MainMenuScreen.build(ui, i18n, 1280, 720));
        assertEquals(MenuAction.PLAY, action);
        screens.show(ScreenManager.Screen.PLAYING);
        session.startLevel(0);

        // Playing → Pause (the manager's push; the screen itself is exercised below).
        screens.push(ScreenManager.Screen.PAUSED);
        assertEquals(ScreenManager.Screen.PAUSED, screens.current());

        // Pause → Settings: Down, Down focuses Settings, Enter opens it.
        action = chooseByKeyboard(ui, 2, () -> PauseScreen.build(ui, i18n, 1280, 720));
        assertEquals(MenuAction.OPEN_SETTINGS, action);
        screens.push(ScreenManager.Screen.SETTINGS);

        // Settings → Back, by mouse on the Back button (318, 648).
        SettingsScreen settingsScreen = new SettingsScreen();
        VideoSettings video = new VideoSettings();
        AtomicInteger videoApplies = new AtomicInteger();
        SettingsScreen.Dependencies deps = new SettingsScreen.Dependencies(video,
                new AudioSettings(), null, null, i18n, null,
                new SettingsScreen.Callbacks() {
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
                    }
                });
        ui.beginFrame(clickAt(350, 660));
        settingsScreen.build(ui, deps, 1280, 720, 1 / 60f);
        ui.endFrame();
        ui.beginFrame(releaseAt(350, 660));
        action = settingsScreen.build(ui, deps, 1280, 720, 1 / 60f);
        ui.endFrame();
        assertEquals(MenuAction.BACK, action);
        assertTrue(screens.pop());
        assertEquals(ScreenManager.Screen.PAUSED, screens.current());

        // Pause → Resume: Down focuses Resume, Enter resumes.
        action = chooseByKeyboard(ui, 1, () -> PauseScreen.build(ui, i18n, 1280, 720));
        assertEquals(MenuAction.RESUME, action);
        assertTrue(screens.pop());
        assertEquals(ScreenManager.Screen.PLAYING, screens.current());

        // Playing → Win (the demo trigger), then Play Again.
        session.update(83.4f);
        session.completeLevel();
        screens.show(ScreenManager.Screen.WIN);
        ui.beginFrame(clickAt(500, 360));
        WinScreen.build(ui, i18n, session, 1280, 720);
        ui.endFrame();
        ui.beginFrame(releaseAt(500, 360));
        action = WinScreen.build(ui, i18n, session, 1280, 720);
        ui.endFrame();
        assertEquals(MenuAction.RESTART_LEVEL, action);
        assertEquals(83.4f, session.bestTimeSeconds(), 0.001f);
    }

    @Test
    void pauseCompleteDemoButtonWinsTheLevel() {
        UiContext ui = new UiContext();
        I18n i18n = new I18n();
        // Resume, Settings, Complete (Demo): three Downs focus the demo button.
        MenuAction action = chooseByKeyboard(ui, 3, () -> PauseScreen.build(ui, i18n, 1280, 720));
        assertEquals(MenuAction.COMPLETE_LEVEL_DEMO, action);
    }

    @Test
    void loseScreenRetriesAndQuitsToMenu() {
        UiContext ui = new UiContext();
        I18n i18n = new I18n();
        MenuAction action = chooseByKeyboard(ui, 1, () -> LoseScreen.build(ui, i18n, 1280, 720));
        assertEquals(MenuAction.RESTART_LEVEL, action);
        // Focus is still on Retry from the first flow, so one Down reaches Quit.
        action = chooseByKeyboard(ui, 1, () -> LoseScreen.build(ui, i18n, 1280, 720));
        assertEquals(MenuAction.QUIT_TO_MENU, action);
    }

    @Test
    void winScreenShowsTheBestTime() {
        UiContext ui = new UiContext();
        I18n i18n = new I18n();
        GameSession session = new GameSession();
        session.startLevel(0);
        session.update(65.2f);
        session.completeLevel();
        ui.beginFrame(idle());
        WinScreen.build(ui, i18n, session, 1280, 720);
        UiDrawList list = ui.endFrame();
        assertTrue(list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Text)
                .map(c -> ((UiDrawList.Text) c).text())
                .anyMatch(t -> t.contains("Level complete in 1:05")
                        && t.contains("Best time: 1:05")));
    }

    @Test
    void loadingScreenDrawsProgress() {
        UiContext ui = new UiContext();
        I18n i18n = new I18n();
        ui.beginFrame(idle());
        LoadingScreen.build(ui, i18n, 1280, 720, 0.5f, null);
        UiDrawList list = ui.endFrame();
        assertTrue(list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Text)
                .map(c -> ((UiDrawList.Text) c).text())
                .anyMatch(t -> t.contains("Preparing the level")));
        // The progress fill is half the panel's content width (404 / 2 = 202).
        assertTrue(list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Rect rect)
                .map(c -> (UiDrawList.Rect) c)
                .anyMatch(r -> r.width() == 202 && r.argb() == UiContext.SLIDER_FILL));
    }
}

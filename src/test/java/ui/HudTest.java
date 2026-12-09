package ui;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import input.ActionMap;
import input.HudPrompt;
import input.InputAction;
import input.InputBinding;
import input.KeyNameProviders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_J;

/**
 * Unit layer: the HUD — lanterns, timer + best time, the
 * remap-aware prompt, transient messages, the controls
 * reminder and the caught vignette, all headless.
 */
@Tag("unit")
class HudTest {

    private static final Path DEFAULT_BINDINGS = Paths.get("config", "default-bindings.json");

    private static UiDrawList buildHud(GameSession session, ActionMap map) {
        return buildHud(session, map, scene.CameraMode.FIRST_PERSON);
    }

    private static UiDrawList buildHud(GameSession session, ActionMap map, scene.CameraMode mode) {
        UiContext ui = new UiContext();
        I18n i18n = new I18n();
        HudPrompt prompt = new HudPrompt(map, KeyNameProviders.qwerty());
        ui.beginFrame(UiInput.idle());
        Hud.build(ui, session, prompt, i18n, map, KeyNameProviders.qwerty(), mode, 1280, 720);
        return ui.endFrame();
    }

    private static List<String> texts(UiDrawList list) {
        return list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Text)
                .map(c -> ((UiDrawList.Text) c).text())
                .toList();
    }

    private static GameSession sessionWithPlay() {
        GameSession session = new GameSession();
        session.startLevel(3);
        session.update(83.4f);
        session.collectLantern();
        session.setPromptAction(InputAction.INTERACT);
        session.showMessage("Hello", 5);
        session.setBestTimeSeconds(65.2f);
        return session;
    }

    @Test
    void hudShowsTimerBestLanternsPromptAndMessage() {
        GameSession session = sessionWithPlay();
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        List<String> texts = texts(buildHud(session, map));
        assertTrue(texts.stream().anyMatch(t -> t.contains("1:23.4")), "timer: " + texts);
        assertTrue(texts.stream().anyMatch(t -> t.contains("1:05")), "best time: " + texts);
        assertTrue(texts.contains("Lanterns"), "lantern label: " + texts);
        assertTrue(texts.contains("Press E — Interact"), "prompt: " + texts);
        assertTrue(texts.contains("Hello"), "message: " + texts);
        assertTrue(texts.stream().anyMatch(t -> t.contains("W") && t.contains("E")),
                "controls reminder: " + texts);
    }

    @Test
    void promptFollowsRemapping() {
        GameSession session = sessionWithPlay();
        ActionMap map = ActionMap.load(DEFAULT_BINDINGS);
        map.bind(InputAction.INTERACT, new InputBinding.KeyBinding(GLFW_KEY_J));
        List<String> texts = texts(buildHud(session, map));
        assertTrue(texts.contains("Press J — Interact"), "prompt after remap: " + texts);
        assertFalse(texts.contains("Press E — Interact"));
    }

    @Test
    void promptReadsTheModeIsometricSaysClickToInteract() {
        GameSession session = sessionWithPlay();
        List<String> texts = texts(buildHud(session, ActionMap.load(DEFAULT_BINDINGS),
                scene.CameraMode.ISOMETRIC));
        assertTrue(texts.contains("Click to interact"), "prompt: " + texts);
        assertFalse(texts.contains("Press E — Interact"));
    }

    @Test
    void promptReadsTheModeFreeShowsNoPromptLine() {
        GameSession session = sessionWithPlay();
        List<String> texts = texts(buildHud(session, ActionMap.load(DEFAULT_BINDINGS),
                scene.CameraMode.FREE));
        assertFalse(texts.stream().anyMatch(t -> t.startsWith("Press ")), "prompt: " + texts);
        assertFalse(texts.contains("Click to interact"));
    }

    @Test
    void hiddenHudDrawsNothing() {
        GameSession session = sessionWithPlay();
        session.toggleHud();
        assertTrue(buildHud(session, ActionMap.load(DEFAULT_BINDINGS)).isEmpty());
    }

    @Test
    void levelWithNoLanternsSaysSo() {
        GameSession session = new GameSession();
        session.startLevel(0);
        session.update(10);
        List<String> texts = texts(buildHud(session, ActionMap.load(DEFAULT_BINDINGS)));
        assertTrue(texts.contains("No lanterns in this scene"), "lanterns: " + texts);
        assertFalse(texts.contains("Lanterns"));
    }

    @Test
    void noPromptWhenNothingIsInteractable() {
        GameSession session = sessionWithPlay();
        session.setPromptAction(null);
        List<String> texts = texts(buildHud(session, ActionMap.load(DEFAULT_BINDINGS)));
        assertFalse(texts.stream().anyMatch(t -> t.startsWith("Press ")), "prompt: " + texts);
    }

    @Test
    void caughtVignetteDrawsRedBorders() {
        GameSession session = sessionWithPlay();
        session.caught(1);
        UiDrawList list = buildHud(session, ActionMap.load(DEFAULT_BINDINGS));
        boolean redBorder = list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Rect rect)
                .map(c -> ((UiDrawList.Rect) c).argb())
                .anyMatch(argb -> (argb & 0x00FFFFFF) == 0x00FF0000 && (argb >>> 24) == 140);
        assertTrue(redBorder, "a red vignette border should be drawn");
    }

    @Test
    void noVignetteWhenNotCaught() {
        GameSession session = sessionWithPlay();
        UiDrawList list = buildHud(session, ActionMap.load(DEFAULT_BINDINGS));
        boolean redBorder = list.commands().stream()
                .filter(c -> c instanceof UiDrawList.Rect)
                .map(c -> ((UiDrawList.Rect) c).argb())
                .anyMatch(argb -> (argb & 0x00FFFFFF) == 0x00FF0000);
        assertFalse(redBorder);
    }
}

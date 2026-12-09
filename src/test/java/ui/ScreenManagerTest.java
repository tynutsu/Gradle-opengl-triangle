package ui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the screen state machine — show / push / pop
 * and the 200 ms fade.
 */
@Tag("unit")
class ScreenManagerTest {

    @Test
    void startsOnTheGivenScreenWithNoFade() {
        ScreenManager screens = new ScreenManager(ScreenManager.Screen.MAIN_MENU);
        assertEquals(ScreenManager.Screen.MAIN_MENU, screens.current());
        assertFalse(screens.isFading());
        assertEquals(1, screens.fadeAlpha(), 0.001f);
        assertEquals(1, screens.depth());
    }

    @Test
    void showReplacesTheStackAndFades() {
        ScreenManager screens = new ScreenManager(ScreenManager.Screen.MAIN_MENU);
        screens.show(ScreenManager.Screen.PLAYING);
        assertEquals(ScreenManager.Screen.PLAYING, screens.current());
        assertTrue(screens.isFading());
        assertEquals(0, screens.fadeAlpha(), 0.001f);
        assertEquals(1, screens.depth());

        screens.update(0.1f);
        assertEquals(0.5f, screens.fadeAlpha(), 0.001f);
        assertTrue(screens.isFading());
        screens.update(0.1f);
        assertEquals(1, screens.fadeAlpha(), 0.001f);
        assertFalse(screens.isFading());
    }

    @Test
    void pushAndPopReturnToTheScreenBelow() {
        ScreenManager screens = new ScreenManager(ScreenManager.Screen.MAIN_MENU);
        screens.show(ScreenManager.Screen.PLAYING);
        screens.update(ScreenManager.FADE_SECONDS);
        screens.push(ScreenManager.Screen.PAUSED);
        assertEquals(ScreenManager.Screen.PAUSED, screens.current());
        assertEquals(2, screens.depth());
        screens.push(ScreenManager.Screen.SETTINGS);
        assertEquals(ScreenManager.Screen.SETTINGS, screens.current());
        assertEquals(3, screens.depth());

        assertTrue(screens.pop());
        assertEquals(ScreenManager.Screen.PAUSED, screens.current());
        assertTrue(screens.pop());
        assertEquals(ScreenManager.Screen.PLAYING, screens.current());
        assertFalse(screens.pop());
        assertEquals(ScreenManager.Screen.PLAYING, screens.current());
    }

    @Test
    void fadeIsTwoHundredMilliseconds() {
        assertEquals(0.2f, ScreenManager.FADE_SECONDS, 0.001f);
    }

    @Test
    void nullScreensAreRejected() {
        ScreenManager screens = new ScreenManager(ScreenManager.Screen.MAIN_MENU);
        assertThrows(IllegalArgumentException.class, () -> screens.show(null));
        assertThrows(IllegalArgumentException.class, () -> screens.push(null));
        assertThrows(IllegalArgumentException.class, () -> new ScreenManager(null));
    }

    @Test
    void negativeDeltaDoesNotRewindTheFade() {
        ScreenManager screens = new ScreenManager(ScreenManager.Screen.MAIN_MENU);
        screens.show(ScreenManager.Screen.PLAYING);
        screens.update(0.1f);
        screens.update(-1);
        assertEquals(0.5f, screens.fadeAlpha(), 0.001f);
    }
}

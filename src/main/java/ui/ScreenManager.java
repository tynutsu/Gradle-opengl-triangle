package ui;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The screen state machine (Chapter 08 §8.1, Issue 17): one
 * screen is current, with a push/pop back stack for the
 * settings screen (opened over the pause menu or the main
 * menu, Back returns to whichever opened it). Every
 * transition fades over {@link #FADE_SECONDS} (200 ms); the
 * caller draws the fade as a black overlay whose alpha is
 * {@code 1 - fadeAlpha()}.
 *
 * <p>Pure logic, no GL: the game drives it once per frame
 * with {@link #update(float)} and reads {@link #current()}.
 */
public final class ScreenManager {

    /** A screen in the game flow. */
    public enum Screen {
        /** The title screen. */
        MAIN_MENU,
        /** Playing the level. */
        PLAYING,
        /** Paused over the level. */
        PAUSED,
        /** Settings, over the menu or the pause screen. */
        SETTINGS,
        /** The level was completed. */
        WIN,
        /** The level was lost. */
        LOSE,
        /** Shown while a level loads. */
        LOADING
    }

    /** Every screen transition fades over 200 ms (Chapter 08 §8.1). */
    public static final float FADE_SECONDS = 0.2f;

    private final Deque<Screen> stack = new ArrayDeque<>();
    private float fadeElapsed = FADE_SECONDS;

    /** Starts on the given screen, with no fade in progress. */
    public ScreenManager(Screen start) {
        if (start == null) {
            throw new IllegalArgumentException("A screen manager needs a start screen");
        }
        stack.push(start);
    }

    /** The current screen (the top of the stack). */
    public Screen current() {
        return stack.peek();
    }

    /** True when the given screen is current. */
    public boolean isCurrent(Screen screen) {
        return stack.peek() == screen;
    }

    /**
     * Replaces the whole stack with the given screen — the
     * menu → game, game → win and win → menu jumps. Starts a fade.
     */
    public void show(Screen screen) {
        if (screen == null) {
            throw new IllegalArgumentException("Cannot show a null screen");
        }
        stack.clear();
        stack.push(screen);
        fadeElapsed = 0;
    }

    /**
     * Pushes a screen over the current one — the settings
     * screen, over the menu or the pause screen. Starts a fade.
     */
    public void push(Screen screen) {
        if (screen == null) {
            throw new IllegalArgumentException("Cannot push a null screen");
        }
        stack.push(screen);
        fadeElapsed = 0;
    }

    /**
     * Pops the top screen, revealing the one below — Back
     * from settings. Returns false (and does nothing) when
     * only one screen is on the stack. Starts a fade.
     */
    public boolean pop() {
        if (stack.size() <= 1) {
            return false;
        }
        stack.pop();
        fadeElapsed = 0;
        return true;
    }

    /** Advances the fade; call once per frame. */
    public void update(float deltaSeconds) {
        if (fadeElapsed < FADE_SECONDS) {
            fadeElapsed = Math.min(FADE_SECONDS, fadeElapsed + Math.max(0, deltaSeconds));
        }
    }

    /** True while a transition is still fading in. */
    public boolean isFading() {
        return fadeElapsed < FADE_SECONDS;
    }

    /** How far the current transition has faded in: 0 at the cut, 1 when fully visible. */
    public float fadeAlpha() {
        return Math.min(1, fadeElapsed / FADE_SECONDS);
    }

    /** The depth of the back stack (1 when a single screen is showing). */
    public int depth() {
        return stack.size();
    }
}

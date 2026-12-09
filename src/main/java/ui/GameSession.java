package ui;

import java.util.Locale;

/**
 * One level's play state, as the HUD and the win/lose
 * screens read it (Chapter 08 §8.3, Issue 17). The game owns
 * one and updates it while {@code PLAYING}; the screens only
 * read it.
 *
 * <p>Honest gaps, recorded in ADR 0016: the demo scene has no
 * lanterns, no catch mechanic and no real objective, so the
 * lantern total is 0 (the HUD says so instead of inventing a
 * count), the win/lose triggers are the demo keys and the
 * pause menu's demo button, and the caught vignette has no
 * live trigger yet — {@link #caught()} exists for the gameplay
 * that will call it.
 */
public final class GameSession {

    /** A time that means "no best time yet". */
    public static final float NO_BEST_TIME = -1;

    private float elapsedSeconds;
    private int lanternsCollected;
    private int lanternsTotal;
    private float bestTimeSeconds = NO_BEST_TIME;
    private boolean hudVisible = true;
    private String transientMessage;
    private float transientRemainingSeconds;
    private float caughtVignetteRemainingSeconds;
    private boolean levelComplete;
    private boolean levelFailed;
    /** The action the HUD prompt shows, or null when nothing is interactable. */
    private input.InputAction promptAction;

    /** A fresh session: nothing collected, no time, HUD on. */
    public GameSession() {
    }

    /** Starts (or restarts) the level: the timer, the outcome and the messages reset. */
    public void startLevel(int lanternsTotal) {
        this.lanternsTotal = Math.max(0, lanternsTotal);
        lanternsCollected = 0;
        elapsedSeconds = 0;
        levelComplete = false;
        levelFailed = false;
        transientMessage = null;
        transientRemainingSeconds = 0;
        caughtVignetteRemainingSeconds = 0;
    }

    /** Advances the timer and the transient message/vignette while playing. */
    public void update(float deltaSeconds) {
        if (levelComplete || levelFailed) {
            return;
        }
        elapsedSeconds += Math.max(0, deltaSeconds);
        if (transientRemainingSeconds > 0) {
            transientRemainingSeconds -= deltaSeconds;
            if (transientRemainingSeconds <= 0) {
                transientMessage = null;
            }
        }
        if (caughtVignetteRemainingSeconds > 0) {
            caughtVignetteRemainingSeconds -= deltaSeconds;
        }
    }

    /** The level was completed: the outcome sticks until the next {@link #startLevel}. */
    public void completeLevel() {
        levelComplete = true;
        if (bestTimeSeconds == NO_BEST_TIME || elapsedSeconds < bestTimeSeconds) {
            bestTimeSeconds = elapsedSeconds;
        }
    }

    /** The level was lost. */
    public void failLevel() {
        levelFailed = true;
    }

    /** A lantern was collected (clamped to the total). */
    public void collectLantern() {
        lanternsCollected = Math.min(lanternsTotal, lanternsCollected + 1);
    }

    /** Shows a transient message for the given seconds. */
    public void showMessage(String message, float seconds) {
        transientMessage = message;
        transientRemainingSeconds = Math.max(0, seconds);
    }

    /** The caught flash: the red vignette shows for the given seconds. */
    public void caught(float seconds) {
        caughtVignetteRemainingSeconds = Math.max(0, seconds);
    }

    /** Toggles the HUD off/on (F12). */
    public void toggleHud() {
        hudVisible = !hudVisible;
    }

    /** The elapsed level time, in seconds. */
    public float elapsedSeconds() {
        return elapsedSeconds;
    }

    /** Lanterns collected so far. */
    public int lanternsCollected() {
        return lanternsCollected;
    }

    /** Lanterns in the level (0 in the demo scene, which has none). */
    public int lanternsTotal() {
        return lanternsTotal;
    }

    /** The best completion time, or {@link #NO_BEST_TIME} when the level was never completed. */
    public float bestTimeSeconds() {
        return bestTimeSeconds;
    }

    /** Restores a persisted best time (the store's job is loading; this is the setter). */
    public void setBestTimeSeconds(float bestTimeSeconds) {
        this.bestTimeSeconds = bestTimeSeconds;
    }

    /** True while the HUD draws. */
    public boolean hudVisible() {
        return hudVisible;
    }

    /** The transient message, or null when none is showing. */
    public String transientMessage() {
        return transientMessage;
    }

    /** True while the red caught vignette shows. */
    public boolean caughtVignetteVisible() {
        return caughtVignetteRemainingSeconds > 0;
    }

    /** How strongly the caught vignette shows, 0..1. */
    public float caughtVignetteStrength() {
        return Math.min(1, Math.max(0, caughtVignetteRemainingSeconds));
    }

    /** True once the level was completed. */
    public boolean levelComplete() {
        return levelComplete;
    }

    /** True once the level was lost. */
    public boolean levelFailed() {
        return levelFailed;
    }

    /** The action the HUD prompt shows, or null. */
    public input.InputAction promptAction() {
        return promptAction;
    }

    /** Sets the action the HUD prompt shows (null hides the prompt). */
    public void setPromptAction(input.InputAction promptAction) {
        this.promptAction = promptAction;
    }

    /** Formats seconds as {@code M:SS} (best times) or {@code M:SS.t} with tenths when asked. */
    public static String formatTime(float seconds) {
        return formatTime(seconds, false);
    }

    /** Formats seconds as {@code M:SS} or, with tenths, {@code M:SS.t}. */
    public static String formatTime(float seconds, boolean tenths) {
        if (seconds < 0 || !Float.isFinite(seconds)) {
            return "--:--";
        }
        int totalSeconds = (int) seconds;
        int minutes = totalSeconds / 60;
        int secs = totalSeconds % 60;
        if (!tenths) {
            return String.format(Locale.ROOT, "%d:%02d", minutes, secs);
        }
        int tenth = (int) ((seconds - totalSeconds) * 10);
        return String.format(Locale.ROOT, "%d:%02d.%d", minutes, secs, tenth);
    }
}

package ui;

/**
 * What a screen asks the game to do (Chapter 08 §8.1): the
 * screens return one of these per frame; the game (Main)
 * owns the transitions. {@link #NONE} means "stay on this
 * screen".
 */
public enum MenuAction {
    /** Stay on the current screen. */
    NONE,
    /** Start (or restart) the level from the menu. */
    PLAY,
    /** Return to playing from the pause screen. */
    RESUME,
    /** Open the settings screen. */
    OPEN_SETTINGS,
    /** Leave the current screen for the main menu. */
    QUIT_TO_MENU,
    /** Restart the level (win/lose screens). */
    RESTART_LEVEL,
    /** Quit the application (main menu). */
    QUIT_GAME,
    /** The demo win trigger, from the pause menu. */
    COMPLETE_LEVEL_DEMO,
    /** Go back to the screen below (settings). */
    BACK
}

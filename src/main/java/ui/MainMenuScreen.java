package ui;

/**
 * The main menu (Chapter 08 §8.1): title, Play / Settings /
 * Quit, over the scene. Centred, keyboard- and gamepad-first:
 * the buttons register with the focus model in order, so Down
 * then Enter starts the game with no mouse at all.
 */
public final class MainMenuScreen {

    private MainMenuScreen() {
    }

    /** Builds one menu frame; returns the player's choice, or {@link MenuAction#NONE}. */
    public static MenuAction build(UiContext ui, I18n i18n, float width, float height) {
        float panelWidth = 380;
        float panelHeight = 320;
        float x = (width - panelWidth) / 2;
        float y = (height - panelHeight) / 2;
        UiRect content = ui.panel("main-menu", i18n.tr("menu.title"),
                new UiRect(x, y, panelWidth, panelHeight));
        float rowY = content.y() + 16;
        ui.label(i18n.tr("menu.title"), content.x(), rowY, 28, UiContext.TEXT);
        rowY += 48;
        MenuAction action = MenuAction.NONE;
        if (ui.accentButton("menu-play", i18n.tr("menu.play"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.PLAY;
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        if (ui.button("menu-settings", i18n.tr("menu.settings"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.OPEN_SETTINGS;
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        if (ui.button("menu-quit", i18n.tr("menu.quit"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.QUIT_GAME;
        }
        rowY += UiContext.ROW_HEIGHT + 24;
        ui.label(i18n.tr("menu.hint"), content.x(), rowY, UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
        ui.endPanel();
        return action;
    }
}

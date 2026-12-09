package ui;

/**
 * The win screen (Chapter 08 §8.1): the completion time and
 * the best time, Play Again / Main Menu.
 */
public final class WinScreen {

    private WinScreen() {
    }

    /** Builds one win frame; returns the player's choice, or {@link MenuAction#NONE}. */
    public static MenuAction build(UiContext ui, I18n i18n, GameSession session,
                                   float width, float height) {
        float panelWidth = 420;
        float panelHeight = 280;
        float x = (width - panelWidth) / 2;
        float y = (height - panelHeight) / 2;
        UiRect content = ui.panel("win", i18n.tr("win.title"),
                new UiRect(x, y, panelWidth, panelHeight));
        float rowY = content.y() + 8;
        ui.label(i18n.tr("win.title"), content.x(), rowY, 28, UiContext.TEXT);
        rowY += 48;
        String message = session.bestTimeSeconds() != GameSession.NO_BEST_TIME
                ? i18n.tr("win.message", GameSession.formatTime(session.elapsedSeconds(), true),
                        GameSession.formatTime(session.bestTimeSeconds()))
                : i18n.tr("win.message_no_best", GameSession.formatTime(session.elapsedSeconds(), true));
        ui.label(message, content.x(), rowY, UiContext.BODY_TEXT_SIZE, UiContext.TEXT);
        rowY += 40;
        MenuAction action = MenuAction.NONE;
        if (ui.accentButton("win-again", i18n.tr("win.play_again"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.RESTART_LEVEL;
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        if (ui.button("win-menu", i18n.tr("win.menu"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.QUIT_TO_MENU;
        }
        ui.endPanel();
        return action;
    }
}

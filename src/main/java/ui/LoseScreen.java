package ui;

/**
 * The lose screen (Chapter 08 §8.1): Try Again / Main Menu.
 */
public final class LoseScreen {

    private LoseScreen() {
    }

    /** Builds one lose frame; returns the player's choice, or {@link MenuAction#NONE}. */
    public static MenuAction build(UiContext ui, I18n i18n, float width, float height) {
        float panelWidth = 420;
        float panelHeight = 260;
        float x = (width - panelWidth) / 2;
        float y = (height - panelHeight) / 2;
        UiRect content = ui.panel("lose", i18n.tr("lose.title"),
                new UiRect(x, y, panelWidth, panelHeight));
        float rowY = content.y() + 8;
        ui.label(i18n.tr("lose.title"), content.x(), rowY, 28, UiContext.TEXT);
        rowY += 48;
        ui.label(i18n.tr("lose.message"), content.x(), rowY, UiContext.BODY_TEXT_SIZE, UiContext.TEXT);
        rowY += 40;
        MenuAction action = MenuAction.NONE;
        if (ui.accentButton("lose-retry", i18n.tr("lose.retry"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.RESTART_LEVEL;
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        if (ui.button("lose-menu", i18n.tr("lose.menu"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.QUIT_TO_MENU;
        }
        ui.endPanel();
        return action;
    }
}

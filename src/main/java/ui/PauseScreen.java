package ui;

/**
 * The pause screen (Chapter 08 §8.1): Resume / Settings /
 * Complete Level (Demo) / Quit to Menu, over the frozen
 * level. The demo button is the mouse-reachable win trigger
 * until the level has a real objective (ADR 0016); it is
 * labelled as a demo, not hidden.
 */
public final class PauseScreen {

    private PauseScreen() {
    }

    /** Builds one pause frame; returns the player's choice, or {@link MenuAction#NONE}. */
    public static MenuAction build(UiContext ui, I18n i18n, float width, float height) {
        float panelWidth = 380;
        float panelHeight = 340;
        float x = (width - panelWidth) / 2;
        float y = (height - panelHeight) / 2;
        UiRect content = ui.panel("pause", i18n.tr("pause.title"),
                new UiRect(x, y, panelWidth, panelHeight));
        float rowY = content.y() + 8;
        MenuAction action = MenuAction.NONE;
        if (ui.accentButton("pause-resume", i18n.tr("pause.resume"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.RESUME;
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        if (ui.button("pause-settings", i18n.tr("pause.settings"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.OPEN_SETTINGS;
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        if (ui.button("pause-complete-demo", i18n.tr("pause.complete_demo"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.COMPLETE_LEVEL_DEMO;
        }
        rowY += UiContext.ROW_HEIGHT + 8;
        if (ui.button("pause-quit", i18n.tr("pause.quit_to_menu"),
                new UiRect(content.x(), rowY, content.width(), UiContext.ROW_HEIGHT))) {
            action = MenuAction.QUIT_TO_MENU;
        }
        rowY += UiContext.ROW_HEIGHT + 24;
        ui.label(i18n.tr("pause.hint"), content.x(), rowY, UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
        ui.endPanel();
        return action;
    }
}

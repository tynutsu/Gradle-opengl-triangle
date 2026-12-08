package ui;

/**
 * The loading screen (Chapter 08 §8.1): title, a progress
 * bar and a message, over a clear background. The game shows
 * it while the level loads, before the first play frame.
 */
public final class LoadingScreen {

    private LoadingScreen() {
    }

    /** Builds one loading frame; draws only, returns nothing. */
    public static void build(UiContext ui, I18n i18n, float width, float height,
                             float progress, String message) {
        float panelWidth = 420;
        float panelHeight = 150;
        float x = (width - panelWidth) / 2;
        float y = (height - panelHeight) / 2;
        UiRect content = ui.panel("loading", i18n.tr("loading.title"),
                new UiRect(x, y, panelWidth, panelHeight));
        float rowY = content.y() + 8;
        ui.label(message == null || message.isEmpty() ? i18n.tr("loading.message") : message,
                content.x(), rowY, UiContext.BODY_TEXT_SIZE, UiContext.TEXT);
        rowY += 32;
        float clamped = Math.min(1, Math.max(0, progress));
        ui.fill(new UiRect(content.x(), rowY, content.width(), 16), UiContext.SLIDER_TRACK_BG);
        ui.fill(new UiRect(content.x(), rowY, content.width() * clamped, 16), UiContext.SLIDER_FILL);
        ui.endPanel();
    }
}

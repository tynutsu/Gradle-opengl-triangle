package ui;

import input.ActionMap;
import input.HudPrompt;
import input.InputAction;
import input.KeyNames;
import scene.CameraMode;

/**
 * The in-game HUD (Chapter 08 §8.3, Issue 17): lantern icons,
 * timer + best time, centre dot, the interaction prompt, a
 * transient message, a controls reminder and the red vignette
 * on catch — all drawn into a {@link UiContext} frame over the
 * scene. F12 toggles it off/on (the {@link GameSession} owns
 * that flag; this class only reads it).
 *
 * <p>Floating text sits on a dark chip (the panel title
 * colour), so white text stays readable over any scene —
 * the game's light sky washes bare white text out.
 *
 * <p>Nothing here invents game state: lanterns come from the
 * session (0 total in the demo scene, which has none — the HUD
 * says so), the prompt shows only when the session names an
 * action, and the vignette shows only while a catch is in
 * progress. The prompt text comes from {@link HudPrompt}, so
 * it follows a remap without this class knowing any binding.
 */
public final class Hud {

    /** The vignette border thickness, in logical pixels. */
    public static final float VIGNETTE_THICKNESS = 28;

    private Hud() {
    }

    /**
     * A dark chip behind floating HUD text, so white text
     * stays readable over any scene — the game's light sky
     * washes bare white text out. The prompt already used
     * this chip; the other floating lines get it too.
     */
    private static void chipLabel(UiContext ui, String text, float x, float y,
                                  float size, int colour) {
        float textWidth = ui.textWidth(text, size);
        ui.fill(new UiRect(x - 8, y - 4, textWidth + 16, 24), UiContext.PANEL_TITLE_BG);
        ui.label(text, x, y, size, colour);
    }

    /**
     * Draws one HUD frame. {@code actionMap} and
     * {@code keyNames} feed the controls reminder and the
     * prompt; either may be null, in which case that line is
     * skipped rather than guessed. {@code mode} is the camera
     * mode the prompt reads (Chapter 15 §15.4): in isometric
     * and top-down the interaction prompt is "Click to
     * interact", in free mode there is no prompt line at all.
     */
    public static void build(UiContext ui, GameSession session, HudPrompt prompt,
                             I18n i18n, ActionMap actionMap, KeyNames keyNames,
                             CameraMode mode, float width, float height) {
        if (session == null || !session.hudVisible()) {
            return;
        }
        float pad = 12;
        // Lanterns, top-left: one diamond per lantern in the
        // level, filled for collected ones. A level with no
        // lanterns says so instead of drawing a row of nothing.
        if (session.lanternsTotal() > 0) {
            // The chip covers the label and the diamond row.
            String label = i18n.tr("hud.lanterns");
            float rowWidth = ui.textWidth(label + "  ", UiContext.BODY_TEXT_SIZE)
                    + session.lanternsTotal() * 20;
            ui.fill(new UiRect(pad - 8, pad - 4, rowWidth + 16, 24), UiContext.PANEL_TITLE_BG);
            ui.label(label, pad, pad, UiContext.BODY_TEXT_SIZE, UiContext.TEXT);
            float x = pad + ui.textWidth(label + "  ", UiContext.BODY_TEXT_SIZE);
            for (int index = 0; index < session.lanternsTotal(); index++) {
                float cx = x + index * 20 + 6;
                float cy = pad + 8;
                if (index < session.lanternsCollected()) {
                    ui.fill(new UiRect(cx - 5, cy - 5, 10, 10), UiContext.BUTTON_ACTIVE_BG);
                } else {
                    ui.drawDiamondGlyph(cx, cy, 6, UiContext.TEXT_DIM);
                }
            }
        } else {
            chipLabel(ui, i18n.tr("hud.no_lanterns"), pad, pad,
                    UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
        }
        // Timer + best time, top-right.
        String time = i18n.tr("hud.time") + " " + GameSession.formatTime(session.elapsedSeconds(), true);
        if (session.bestTimeSeconds() != GameSession.NO_BEST_TIME) {
            time += "  ·  " + i18n.tr("hud.best") + " "
                    + GameSession.formatTime(session.bestTimeSeconds());
        }
        float timeWidth = ui.textWidth(time, UiContext.BODY_TEXT_SIZE);
        chipLabel(ui, time, width - pad - timeWidth, pad, UiContext.BODY_TEXT_SIZE, UiContext.TEXT);
        // Centre dot.
        ui.fill(new UiRect(width / 2 - 2, height / 2 - 2, 4, 4), UiContext.TEXT);
        // Interaction prompt, bottom-centre — only when the
        // session names an action, and only when a prompt
        // reader was supplied. Remap-aware by construction,
        // and mode-aware: free mode has no interaction, so
        // the prompt is null and no line is drawn.
        if (session.promptAction() != null && prompt != null) {
            String promptText = prompt.promptFor(session.promptAction(), mode);
            if (promptText != null) {
                float promptWidth = ui.textWidth(promptText, UiContext.TEXT_SIZE);
                chipLabel(ui, promptText, (width - promptWidth) / 2, height - 64,
                        UiContext.TEXT_SIZE, UiContext.TEXT);
            }
        }
        // Transient message, centre.
        if (session.transientMessage() != null) {
            String message = session.transientMessage();
            float messageWidth = ui.textWidth(message, UiContext.TEXT_SIZE);
            chipLabel(ui, message, (width - messageWidth) / 2, height * 0.3f,
                    UiContext.TEXT_SIZE, UiContext.TEXT);
        }
        // Controls reminder, bottom-left — the bound keys, so a
        // remap updates the reminder as well as the prompt.
        if (actionMap != null && keyNames != null) {
            String reminder = i18n.tr("hud.controls",
                    actionMap.describe(InputAction.MOVE_FORWARD, keyNames)
                            + "/" + actionMap.describe(InputAction.MOVE_LEFT, keyNames)
                            + "/" + actionMap.describe(InputAction.MOVE_BACK, keyNames)
                            + "/" + actionMap.describe(InputAction.MOVE_RIGHT, keyNames),
                    actionMap.describe(InputAction.INTERACT, keyNames),
                    actionMap.describe(InputAction.PAUSE, keyNames));
            chipLabel(ui, reminder, pad, height - 24, UiContext.BODY_TEXT_SIZE, UiContext.TEXT_DIM);
        }
        // Red vignette while a catch is in progress.
        if (session.caughtVignetteVisible()) {
            int alpha = (int) (session.caughtVignetteStrength() * 140);
            int red = (alpha << 24) | 0xFF0000;
            ui.fill(new UiRect(0, 0, width, VIGNETTE_THICKNESS), red);
            ui.fill(new UiRect(0, height - VIGNETTE_THICKNESS, width, VIGNETTE_THICKNESS), red);
            ui.fill(new UiRect(0, 0, VIGNETTE_THICKNESS, height), red);
            ui.fill(new UiRect(width - VIGNETTE_THICKNESS, 0, VIGNETTE_THICKNESS, height), red);
        }
    }
}

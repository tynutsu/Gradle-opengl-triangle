package input;

import scene.CameraMode;

/**
 * The HUD prompt (Chapter 08 §8.3, read from the action
 * map — Chapter 06): the interaction prompt shows the
 * currently bound key, so remapping updates the prompt
 * automatically. The full HUD is Phase 7; this class is the
 * prompt text the game and the editor's Play overlay show
 * today, and the unit test that proves a remap changes it.
 */
public final class HudPrompt {

    private final ActionMap actionMap;
    private final KeyNames keyNames;

    /** A prompt reader over an action map. */
    public HudPrompt(ActionMap actionMap, KeyNames keyNames) {
        if (actionMap == null || keyNames == null) {
            throw new IllegalArgumentException("A HUD prompt needs an action map and key names");
        }
        this.actionMap = actionMap;
        this.keyNames = keyNames;
    }

    /**
     * The prompt for an action, e.g. {@code "Press E —
     * Interact"} or {@code "Press J — Jump"} after Jump is
     * remapped to J. An unbound action reads
     * {@code "<action> — Unbound"} so the player can see
     * what to fix.
     */
    public String promptFor(InputAction action) {
        return "Press " + actionMap.describe(action, keyNames) + " — " + action.displayName();
    }

    /**
     * The prompt for an action in a camera mode (Chapter 15
     * §15.4): the prompt reads the mode, it is not hard-coded.
     * The interaction prompt changes with the mode — in
     * isometric and top-down it is {@code "Click to interact"},
     * because the interaction there is a click, not a key —
     * and in free mode there is no interaction, so the
     * interaction prompt is null and the HUD shows no prompt
     * line. Every other action reads exactly as
     * {@link #promptFor(InputAction)} in every mode.
     */
    public String promptFor(InputAction action, CameraMode mode) {
        if (action == InputAction.INTERACT) {
            return interactPrompt(mode);
        }
        return promptFor(action);
    }

    /**
     * The interaction prompt for a camera mode. The click
     * action the isometric prompt names arrives with
     * click-to-interact (Issue 19, deferred pending Issue 44
     * — ADR 0018); the prompt switch itself reads only the
     * mode, so it is not deferred with it.
     *
     * @return the prompt text, or null in free mode (no
     *         interaction there, so no prompt line)
     */
    public String interactPrompt(CameraMode mode) {
        return switch (mode) {
            case ISOMETRIC, TOP_DOWN -> "Click to interact";
            case FREE -> null;
            default -> promptFor(InputAction.INTERACT);
        };
    }

    /** The prompt with a custom verb, e.g. {@code "Hold Shift — Sprint"}. */
    public String promptFor(InputAction action, String verb) {
        return verb + " " + actionMap.describe(action, keyNames) + " — " + action.displayName();
    }
}

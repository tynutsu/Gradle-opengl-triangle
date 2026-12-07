package input;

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

    /** The prompt with a custom verb, e.g. {@code "Hold Shift — Sprint"}. */
    public String promptFor(InputAction action, String verb) {
        return verb + " " + actionMap.describe(action, keyNames) + " — " + action.displayName();
    }
}

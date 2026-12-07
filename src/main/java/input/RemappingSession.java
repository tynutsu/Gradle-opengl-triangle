package input;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;

/**
 * One rebind capture (Chapter 06 §6.6): click a binding in
 * the Controls UI, the row shows "Press a key or button…
 * (Esc to cancel)", and the next key/button/axis pressed
 * becomes the binding. Rules, enforced here and shown in
 * the UI:
 *
 * <ul>
 *   <li>Escape cancels a rebind; it is never itself bindable
 *       as a game action (Escape is reserved for pause/menu,
 *       and the UI says so).</li>
 *   <li>Mouse movement (look) cannot be bound to a button
 *       action, and a button cannot be bound to an axis
 *       action — the capture filters by the action's type.</li>
 *   <li>A binding already used by another action produces a
 *       conflict: Swap exchanges the two bindings, Replace
 *       unbinds the other action (leaving it unbound, shown
 *       in red), Cancel keeps everything. There is no silent
 *       steal.</li>
 * </ul>
 *
 * <p>The session is pure logic over {@link ActionMap}: the UI
 * feeds it the next input (from the input manager's raw
 * frame) and reads the outcome. It never touches GLFW.
 */
public final class RemappingSession {

    /** What happened to a capture attempt. */
    public enum Outcome {
        /** No capture is in progress, or the input was not usable for this action. */
        IGNORED,
        /** The binding was applied with no conflict. */
        APPLIED,
        /** The binding conflicts with another action: resolve it with {@link #resolve(Resolution)}. */
        CONFLICT,
        /** Escape was pressed: the capture was cancelled. */
        CANCELLED
    }

    /** How a conflict is resolved. */
    public enum Resolution {
        /** Exchange the two bindings. */
        SWAP,
        /** Unbind the other action, leaving it unbound. */
        REPLACE,
        /** Keep everything as it was. */
        CANCEL
    }

    private final ActionMap actionMap;
    private InputAction capturing;
    private ActionMap.Conflict pendingConflict;
    private InputBinding pendingBinding;

    /** Starts a session over an action map (its bindings are mutated by captures). */
    public RemappingSession(ActionMap actionMap) {
        if (actionMap == null) {
            throw new IllegalArgumentException("Remapping needs an action map");
        }
        this.actionMap = actionMap;
    }

    /** The action being rebound, or null when no capture is in progress. */
    public InputAction capturing() {
        return capturing;
    }

    /** True while a capture is in progress. */
    public boolean isCapturing() {
        return capturing != null;
    }

    /** The conflict awaiting resolution, or null when there is none. */
    public ActionMap.Conflict pendingConflict() {
        return pendingConflict;
    }

    /** Starts capturing for an action (any previous capture is abandoned). */
    public void start(InputAction action) {
        capturing = action;
        pendingConflict = null;
        pendingBinding = null;
    }

    /** Cancels the capture in progress (a no-op when none is). */
    public void cancel() {
        capturing = null;
        pendingConflict = null;
        pendingBinding = null;
    }

    /**
     * Offers a key press as the next binding. Escape cancels
     * and is never bindable. Returns the outcome; on
     * {@link Outcome#CONFLICT} resolve it with
     * {@link #resolve(Resolution)}.
     */
    public Outcome captureKey(int glfwKeyCode) {
        if (capturing == null) {
            return Outcome.IGNORED;
        }
        if (glfwKeyCode == GLFW_KEY_ESCAPE) {
            cancel();
            return Outcome.CANCELLED;
        }
        return capture(new InputBinding.KeyBinding(glfwKeyCode));
    }

    /** Offers a mouse button press as the next binding. */
    public Outcome captureMouseButton(int glfwButton) {
        if (capturing == null) {
            return Outcome.IGNORED;
        }
        return capture(new InputBinding.MouseButtonBinding(glfwButton));
    }

    /** Offers a gamepad button press as the next binding. */
    public Outcome captureGamepadButton(GamepadButton button) {
        if (capturing == null) {
            return Outcome.IGNORED;
        }
        return capture(new InputBinding.GamepadButtonBinding(button));
    }

    /** Offers a gamepad axis movement as the next binding (for axis actions). */
    public Outcome captureGamepadAxis(GamepadAxis axis) {
        if (capturing == null) {
            return Outcome.IGNORED;
        }
        return capture(new InputBinding.GamepadAxisBinding(axis,
                InputBinding.GamepadAxisBinding.Direction.FULL));
    }

    /** Offers mouse movement as the next binding (for the look action). */
    public Outcome captureMouseAxis(InputBinding.MouseAxisBinding.Axis axis) {
        if (capturing == null) {
            return Outcome.IGNORED;
        }
        return capture(new InputBinding.MouseAxisBinding(axis));
    }

    /**
     * The capture itself: type-filtered (a button cannot be
     * bound to an axis action, an axis cannot be bound to a
     * button action), then conflict-checked.
     */
    private Outcome capture(InputBinding binding) {
        InputAction action = capturing;
        if (action.type() == InputAction.Type.BUTTON && binding.isAxis()) {
            return Outcome.IGNORED;
        }
        if (action.type() == InputAction.Type.AXIS_2D && !binding.isAxis()) {
            return Outcome.IGNORED;
        }
        ActionMap.Conflict conflict = actionMap.conflictFor(action, binding);
        if (conflict != null) {
            pendingConflict = conflict;
            pendingBinding = binding;
            return Outcome.CONFLICT;
        }
        actionMap.bind(action, binding);
        capturing = null;
        return Outcome.APPLIED;
    }

    /**
     * Resolves the pending conflict. Swap exchanges the two
     * bindings; Replace unbinds the other action (leaving it
     * unbound); Cancel keeps everything. Returns false when
     * there is no pending conflict.
     */
    public boolean resolve(Resolution resolution) {
        if (pendingConflict == null || pendingBinding == null || capturing == null) {
            return false;
        }
        InputAction action = capturing;
        InputAction other = pendingConflict.otherAction();
        InputBinding binding = pendingBinding;
        switch (resolution) {
            case SWAP -> {
                // Swap exchanges the two bindings in their
                // slots: this action takes the conflicting
                // binding where its old primary was, and the
                // other action takes this action's old primary
                // where the conflicting binding was — so the
                // HUD prompt keeps showing the keyboard key.
                InputBinding oldPrimary = actionMap.primaryBinding(action);
                actionMap.setBindings(action, swapped(
                        actionMap.bindingsFor(action), oldPrimary, binding));
                actionMap.setBindings(other, swapped(
                        actionMap.bindingsFor(other), binding, oldPrimary));
            }
            case REPLACE -> {
                actionMap.unbind(other, binding);
                actionMap.bind(action, binding);
            }
            case CANCEL -> {
                // Nothing changes.
            }
        }
        capturing = null;
        pendingConflict = null;
        pendingBinding = null;
        return true;
    }

    /**
     * A binding list with {@code outgoing} replaced by
     * {@code incoming} in the same slot (or appended when
     * {@code outgoing} is null, i.e. the action was
     * unbound, or removed when {@code incoming} is null).
     */
    private static List<InputBinding> swapped(List<InputBinding> list,
                                              InputBinding outgoing, InputBinding incoming) {
        List<InputBinding> swapped = new ArrayList<>(list);
        int index = outgoing == null ? -1 : swapped.indexOf(outgoing);
        if (index >= 0) {
            if (incoming == null) {
                swapped.remove(index);
            } else {
                swapped.set(index, incoming);
            }
        } else if (incoming != null) {
            swapped.add(incoming);
        }
        return swapped;
    }
}

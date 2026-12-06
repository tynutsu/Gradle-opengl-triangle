package editor;

import java.util.List;

/**
 * Several commands as one undo step (Chapter 04 §4.5): setting
 * the main camera unsets the others in the same step, so one
 * Ctrl-Z restores the previous main camera instead of leaving
 * the scene with none. The commands run in order; each validates
 * first, so a failure leaves the earlier ones applied — the
 * callers only compose commands that cannot fail after their
 * own validation (a camera switch is always valid).
 */
public final class CompositeCommand implements EditorCommand {

    private final List<EditorCommand> commands;
    private final String label;

    public CompositeCommand(List<EditorCommand> commands, String label) {
        if (commands == null || commands.isEmpty()) {
            throw new IllegalArgumentException("A composite command needs at least one command");
        }
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("A command needs a label for the Edit menu");
        }
        this.commands = List.copyOf(commands);
        this.label = label;
    }

    @Override
    public void execute() {
        for (EditorCommand command : commands) {
            command.execute();
        }
    }

    @Override
    public void undo() {
        for (int index = commands.size() - 1; index >= 0; index--) {
            commands.get(index).undo();
        }
    }

    @Override
    public String label() {
        return label;
    }
}

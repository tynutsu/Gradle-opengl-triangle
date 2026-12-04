package scene;

import java.nio.file.Path;

/**
 * A scene file that cannot be loaded (Chapter 02 §2.4.2). A checked
 * exception, so callers handle it: loading throws, never returns a
 * half-loaded scene, and a previous scene (if any) is untouched.
 */
public final class SceneLoadException extends Exception {

    /** The file that failed to load, or null when loading from a JSON string. */
    private final Path file;

    /** A line hint into the file, or -1 when the position is not known. */
    private final int lineHint;

    public SceneLoadException(String message, Path file, int lineHint) {
        super(message);
        this.file = file;
        this.lineHint = lineHint;
    }

    public SceneLoadException(String message, Path file) {
        this(message, file, -1);
    }

    public Path file() {
        return file;
    }

    public int lineHint() {
        return lineHint;
    }
}

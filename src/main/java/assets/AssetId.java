package assets;

import java.nio.file.Path;

/**
 * The canonical asset-id rule (Chapter 13 §13.1a, decided): an
 * asset id is the path of the file relative to {@code assets/},
 * with forward slashes, e.g. {@code textures/brick.png} or
 * {@code audio/sfx/door.ogg}. The prefixed forms
 * ({@code primitive:triangle}, {@code material:white},
 * {@code audio:sfx/click}) are built-in ids only — a file asset
 * never uses one, and this class rejects them as file ids.
 *
 * <p>Ids are stable across machines because they never contain an
 * absolute path. They survive a rename only when the rename goes
 * through the editor (see {@link AssetDatabase#rename}), which
 * rewrites every reference; a rename done in the file manager
 * breaks references, and the database reports them as missing
 * instead of silently pointing at the old file.</p>
 */
public final class AssetId {

    private AssetId() {
    }

    /**
     * The id of a file under the assets root: its relative path
     * with forward slashes. Throws {@link IllegalArgumentException}
     * if the file is not under the root.
     */
    public static String canonical(Path assetsRoot, Path file) {
        Path relative = assetsRoot.toAbsolutePath().normalize()
                .relativize(file.toAbsolutePath().normalize());
        String id = relative.toString().replace('\\', '/');
        if (id.equals("..") || id.startsWith("../")) {
            throw new IllegalArgumentException(
                    "File " + file + " is not under the assets root " + assetsRoot);
        }
        return id;
    }

    /** True when the id could be a file asset id (see {@link #validate}). */
    public static boolean isValid(String id) {
        try {
            validate(id);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Rejects anything that is not a file asset id: blank ids,
     * absolute paths, backslashes, {@code ..} segments, and the
     * built-in prefixed forms ({@code primitive:*},
     * {@code material:*}, {@code audio:sfx/*}).
     */
    public static void validate(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("An asset id must not be blank");
        }
        if (id.startsWith("/") || id.contains("\\") || id.contains("..")) {
            throw new IllegalArgumentException(
                    "Asset id '" + id + "' must be a path relative to assets/, with forward slashes");
        }
        if (id.contains(":") || id.startsWith("audio:sfx/")) {
            throw new IllegalArgumentException(
                    "Asset id '" + id + "' uses a built-in prefixed form; file assets use path-relative ids "
                            + "(Chapter 13 §13.1a)");
        }
    }

    /** True for the built-in ids, which are never file assets and never reported as missing. */
    public static boolean isBuiltIn(String id) {
        return id != null && (id.startsWith("primitive:") || id.startsWith("material:")
                || id.startsWith("audio:sfx/"));
    }
}

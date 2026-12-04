package assets;

import java.nio.file.Path;
import java.util.Locale;

/**
 * The type of an asset (Chapter 13 §13.2). The type is decided by
 * the file extension, never by sniffing content — a file called
 * {@code brick.png} is a texture even if its bytes are not a PNG
 * (that is the importer's job to reject, with a named error).
 *
 * <p>Issue 07 (Phase 11a) ships importers for {@link #TEXTURE} and
 * {@link #AUDIO} only. {@link #MESH} and {@link #FONT} are recorded
 * in the database with their type and hash, but their importers
 * arrive later (mesh/glTF with Issue 22, fonts with Phase 7); a
 * mesh or font record therefore has no imported form yet, and that
 * is recorded on the record rather than hidden. {@link #SCENE},
 * {@link #MATERIAL} and {@link #SCRIPT} need no importer — their
 * file <em>is</em> their runtime form — but they are typed so the
 * database can list dependencies and the rename operation can find
 * the files that reference an asset.</p>
 */
public enum AssetType {

    TEXTURE,
    AUDIO,
    MESH,
    MATERIAL,
    SCENE,
    SCRIPT,
    FONT,
    OTHER;

    /** Classifies a file by extension. Unknown extensions are {@link #OTHER}, never an error. */
    public static AssetType forFile(Path file) {
        String name = file.getFileName() == null ? "" : file.getFileName().toString();
        if (name.endsWith(".scene.json")) {
            return SCENE;
        }
        if (name.endsWith(".material.json")) {
            return MATERIAL;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        int dot = lower.lastIndexOf('.');
        String extension = dot < 0 ? "" : lower.substring(dot + 1);
        return switch (extension) {
            case "png", "jpg", "jpeg" -> TEXTURE;
            case "wav", "ogg" -> AUDIO;
            case "obj", "gltf", "glb" -> MESH;
            case "lua" -> SCRIPT;
            case "ttf" -> FONT;
            default -> OTHER;
        };
    }

    /** The lower-case name used in {@code .assetdb.json}. */
    public String jsonName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Parses a {@link #jsonName()}; unknown names become {@link #OTHER}, never an exception. */
    public static AssetType fromJsonName(String name) {
        if (name == null) {
            return OTHER;
        }
        try {
            return AssetType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}

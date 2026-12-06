package editor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;

/**
 * The editor's autosave (Chapter 04 §4.5): every 5 minutes
 * (configurable) the dirty scene is saved to
 * {@code assets/scenes/.autosave/<name>.scene.json} — autosave
 * never overwrites the real file. On the next open, a newer
 * autosave offers a "Recovered autosave available" prompt.
 *
 * <p>Pure logic over a {@link Clock}, so tests drive time
 * directly instead of waiting five minutes. The editor calls
 * {@link #maybeAutosave} once per frame with the current dirty
 * flag; the manager remembers when it last wrote, so a scene
 * that stays dirty is written at most once per interval.
 */
public final class AutosaveManager {

    /** The directory under the scenes folder that holds autosaves. */
    public static final String AUTOSAVE_DIR_NAME = ".autosave";

    /** The default interval, in minutes (Chapter 04 §4.5: 5, configurable). */
    public static final int DEFAULT_INTERVAL_MINUTES = 5;

    private final SceneSerializer serializer;
    private final Clock clock;
    private final Duration interval;
    private Instant lastWrite;

    /**
     * @param intervalMinutes how often a dirty scene is autosaved; 0 or negative disables autosave.
     */
    public AutosaveManager(SceneSerializer serializer, Clock clock, int intervalMinutes) {
        this.serializer = serializer;
        this.clock = clock;
        this.interval = intervalMinutes <= 0 ? null : Duration.ofMinutes(intervalMinutes);
        this.lastWrite = null;
    }

    /** The autosave path for a scene file. */
    public static Path autosavePathFor(Path scenePath) {
        Path directory = scenePath.toAbsolutePath().getParent();
        String fileName = scenePath.getFileName().toString();
        return directory.resolve(AUTOSAVE_DIR_NAME).resolve(fileName);
    }

    /** True when an autosave file exists for this scene. */
    public static boolean hasAutosave(Path scenePath) {
        return Files.exists(autosavePathFor(scenePath));
    }

    /** True when the autosave is newer than the scene file (or the scene file is missing). */
    public static boolean autosaveNewerThanScene(Path scenePath) throws IOException {
        Path autosave = autosavePathFor(scenePath);
        if (!Files.exists(autosave)) {
            return false;
        }
        if (!Files.exists(scenePath)) {
            return true;
        }
        return Files.getLastModifiedTime(autosave).toMillis()
                > Files.getLastModifiedTime(scenePath).toMillis();
    }

    /**
     * Writes the autosave now when the scene is dirty and the
     * interval has passed since the last write (or no write has
     * happened yet). Returns the autosave path when it wrote,
     * empty otherwise. A clean scene never writes.
     */
    public Optional<Path> maybeAutosave(Scene scene, Path scenePath, boolean dirty) throws IOException {
        if (interval == null || !dirty) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        if (lastWrite != null && Duration.between(lastWrite, now).compareTo(interval) < 0) {
            return Optional.empty();
        }
        Path autosave = autosavePathFor(scenePath);
        Files.createDirectories(autosave.getParent());
        serializer.save(scene, autosave);
        lastWrite = now;
        return Optional.of(autosave);
    }

    /** Loads the autosave for a scene (the recovery prompt's "Recover"). */
    public Scene loadAutosave(Path scenePath) throws SceneLoadException {
        return serializer.load(autosavePathFor(scenePath));
    }

    /** Deletes the autosave for a scene (the recovery prompt's "Discard", or a clean save). */
    public static void discard(Path scenePath) throws IOException {
        Files.deleteIfExists(autosavePathFor(scenePath));
    }
}

package assets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Hot reload (Chapter 13 §13.4): the watcher, the database and
 * the runtime forms, in one place. On a change the file is
 * re-imported, the database is updated, and every listener is
 * notified — the renderer swaps the texture, the audio manager
 * reloads the clip, the scripting system reloads the Lua. If
 * re-import fails, the old version keeps running and the error is
 * reported to the listeners (and the log) with the file and the
 * reason — a typo must never kill the game.
 *
 * <p>Swap-then-delete: the new imported form is fully built before
 * it replaces the old one, and the old one is released only after
 * the swap — there is never a frame with a missing texture. In
 * this phase the runtime forms are the imported metadata (the GPU
 * upload arrives with the renderer in Phase 2, which is when the
 * "delete" half becomes a real GPU delete); the ordering — import
 * fully, then swap, then release — is already enforced here and
 * tested.</p>
 *
 * <p>Hot reload is disabled in a shipped build via the single flag
 * {@code engine.hotReload} (default on in development, off in
 * release): when it is off, the watcher never starts and files
 * are only (re)imported by an explicit rescan.</p>
 */
public final class HotReloadService {

    private static final Logger LOGGER = LoggerFactory.getLogger(HotReloadService.class);

    /** Notified on the watcher thread; implementations must be quick and never block. */
    public interface Listener {
        /** The asset was re-imported (or created) and its runtime form swapped in. */
        void onAssetReloaded(String assetId, AssetRecord record);

        /** The asset was deleted; its runtime form was released. */
        void onAssetRemoved(String assetId);

        /** Re-import failed; the old version keeps running. */
        void onReloadFailed(String assetId, String error);
    }

    private final AssetDatabase database;
    private final boolean enabled;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Map<String, Object> runtimeForms = new ConcurrentHashMap<>();
    private AssetWatcher watcher;

    public HotReloadService(AssetDatabase database, boolean enabled) {
        this.database = database;
        this.enabled = enabled;
    }

    /** The database this service keeps up to date. */
    public AssetDatabase database() {
        return database;
    }

    /** The imported runtime form of an asset (an {@link ImportedTexture} or {@link ImportedAudio}). */
    public Optional<Object> runtimeForm(String assetId) {
        return Optional.ofNullable(runtimeForms.get(assetId));
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    /**
     * Loads the database (rebuilding it if it is missing) and, when
     * hot reload is enabled, starts the watcher. The runtime forms
     * are filled from the database on start, so a texture edited
     * before the game started is already current.
     */
    public void start() throws IOException {
        database.load();
        for (AssetRecord record : database.all()) {
            putRuntimeForm(record);
        }
        if (!enabled) {
            LOGGER.info("Hot reload is off (engine.hotReload=false); assets are only imported on rescan");
            return;
        }
        watcher = new AssetWatcher(database.assetsRoot(), this::onWatchedChange);
        watcher.start();
    }

    /** Stops the watcher. Safe to call when never started. */
    public void stop() {
        if (watcher != null) {
            watcher.stop();
            watcher = null;
        }
    }

    /** Re-imports one file now, outside the watcher (an explicit reimport / rescan). */
    public Optional<AssetRecord> reloadNow(Path file) throws IOException {
        Optional<AssetRecord> record = database.updateFile(file);
        database.save();
        if (record.isPresent()) {
            swapIn(record.get());
            listeners.forEach(listener -> listener.onAssetReloaded(record.get().id(), record.get()));
        } else {
            String id = AssetId.canonical(database.assetsRoot(), file);
            runtimeForms.remove(id);
            listeners.forEach(listener -> listener.onAssetRemoved(id));
        }
        return record;
    }

    private void onWatchedChange(String assetId, AssetWatcher.Kind kind) {
        Path file = database.assetsRoot().resolve(assetId);
        try {
            if (kind == AssetWatcher.Kind.DELETED || Files.notExists(file)) {
                database.updateFile(file);
                database.save();
                runtimeForms.remove(assetId);
                listeners.forEach(listener -> listener.onAssetRemoved(assetId));
                LOGGER.info("Asset '{}' was deleted; removed from the database", assetId);
                return;
            }
            Optional<AssetRecord> record = database.updateFile(file);
            database.save();
            if (record.isEmpty()) {
                return;
            }
            AssetRecord updated = record.get();
            if (!updated.valid()) {
                // Re-import failed: the old version keeps running.
                // The record is marked invalid in the database, but
                // the runtime form is NOT swapped — see swapIn.
                LOGGER.error("Hot reload of '{}' failed: {}; keeping the previous version",
                        assetId, updated.error());
                listeners.forEach(listener -> listener.onReloadFailed(assetId, updated.error()));
                return;
            }
            swapIn(updated);
            listeners.forEach(listener -> listener.onAssetReloaded(assetId, updated));
            LOGGER.info("Hot-reloaded asset '{}'", assetId);
        } catch (IOException e) {
            LOGGER.error("Hot reload of '{}' failed: {}; keeping the previous version", assetId, e.getMessage());
            listeners.forEach(listener -> listener.onReloadFailed(assetId, e.getMessage()));
        }
    }

    /**
     * Swaps a new runtime form in after it is fully imported, and
     * only then releases the old one (swap-then-delete, §13.4).
     * The old form is dropped from the map after the new one is
     * in place; with no GPU upload yet, "release" is dropping the
     * reference — Phase 2 adds the GPU delete here.
     */
    private void swapIn(AssetRecord record) {
        Object previous = putRuntimeForm(record);
        if (previous != null) {
            LOGGER.debug("Released the previous runtime form of '{}' after swapping in the new one",
                    record.id());
        }
    }

    /** Builds the runtime form for a record and stores it; returns the form it replaced, if any. */
    private Object putRuntimeForm(AssetRecord record) {
        if (!record.valid()) {
            return runtimeForms.remove(record.id());
        }
        return switch (record.assetType()) {
            case TEXTURE -> {
                if (record.width() == null) {
                    yield runtimeForms.remove(record.id());
                }
                yield runtimeForms.put(record.id(), new ImportedTexture(record.id(), record.width(),
                        record.height(), record.format(), Boolean.TRUE.equals(record.downscaled()),
                        record.sha256()));
            }
            case AUDIO -> {
                if (record.sampleRate() == null) {
                    yield runtimeForms.remove(record.id());
                }
                yield runtimeForms.put(record.id(), new ImportedAudio(record.id(), record.format(),
                        record.sampleRate(), record.channels(), record.durationSeconds(),
                        Boolean.TRUE.equals(record.downmixedToMono()), record.sha256()));
            }
            default -> runtimeForms.remove(record.id());
        };
    }
}

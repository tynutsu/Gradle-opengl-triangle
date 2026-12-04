package assets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * The file watcher (Chapter 13 §13.4): a JDK {@link WatchService}
 * monitoring {@code assets/} recursively. The plan lets the
 * implementation choose WatchService or a 1-second poll; this is
 * WatchService (see ADR 0005), with the polling fallback kept as
 * {@link AssetDatabase#rebuild()} — a manual rescan the editor
 * can trigger when the watcher reports nothing for a while.
 *
 * <p>Events are debounced: editors that save by writing a
 * temporary file and renaming it, or that flush in several writes,
 * produce a burst of events for one logical change, and the
 * listener must see one change, not five. A path is reported at
 * most once per {@link #DEBOUNCE_MILLIS}. The database file
 * itself, thumbnails and temporary files never produce events —
 * the database is written by this pipeline, and reporting its own
 * writes would re-import in a loop.</p>
 *
 * <p>The watcher thread is a daemon: it never keeps the game or a
 * test JVM alive on its own.</p>
 */
public final class AssetWatcher {

    private static final Logger LOGGER = LoggerFactory.getLogger(AssetWatcher.class);

    /**
     * Events for one path and one kind closer together than this
     * are one change. The kind is part of the key on purpose: an
     * editor that saves by writing a temporary file and renaming
     * it produces a DELETE followed, milliseconds later, by a
     * CREATE for the same path — debouncing across kinds would
     * swallow the CREATE and leave the asset deleted.
     */
    static final long DEBOUNCE_MILLIS = 150;

    /** What changed. */
    public enum Kind {
        CREATED, MODIFIED, DELETED
    }

    /** Notified on the watcher thread; implementations must be quick and never block. */
    public interface Listener {
        void onAssetChanged(String assetId, Kind kind);
    }

    private final Path assetsRoot;
    private final Listener listener;
    private WatchService watchService;
    private Thread thread;
    private final Map<WatchKey, Path> keys = new HashMap<>();
    private final Map<String, Long> lastReportedMillis = new ConcurrentHashMap<>();
    private volatile boolean running;

    public AssetWatcher(Path assetsRoot, Listener listener) {
        this.assetsRoot = assetsRoot.toAbsolutePath().normalize();
        this.listener = listener;
    }

    /** Starts watching (registers every directory under the assets root). */
    public synchronized void start() throws IOException {
        if (running) {
            return;
        }
        watchService = FileSystems.getDefault().newWatchService();
        Files.walkFileTree(assetsRoot, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                register(dir);
                return FileVisitResult.CONTINUE;
            }
        });
        running = true;
        thread = new Thread(this::run, "asset-watcher");
        thread.setDaemon(true);
        thread.start();
        LOGGER.info("Watching assets at {} for changes", assetsRoot);
    }

    /** Stops watching. Safe to call when not started. */
    public synchronized void stop() {
        running = false;
        if (watchService != null) {
            try {
                watchService.close();
            } catch (IOException e) {
                LOGGER.warn("Could not close the asset watcher: {}", e.getMessage());
            }
        }
        if (thread != null) {
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void register(Path directory) throws IOException {
        WatchKey key = directory.register(watchService,
                StandardWatchEventKinds.ENTRY_CREATE,
                StandardWatchEventKinds.ENTRY_MODIFY,
                StandardWatchEventKinds.ENTRY_DELETE);
        keys.put(key, directory);
    }

    private void run() {
        while (running) {
            final WatchKey key;
            try {
                key = watchService.poll(200, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (ClosedWatchServiceException e) {
                return;
            }
            if (key == null) {
                continue;
            }
            Path directory = keys.get(key);
            if (directory == null) {
                key.reset();
                continue;
            }
            for (WatchEvent<?> event : key.pollEvents()) {
                handle(directory, event);
            }
            if (!key.reset()) {
                keys.remove(key);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void handle(Path directory, WatchEvent<?> event) {
        WatchEvent.Kind<?> kind = event.kind();
        if (kind == StandardWatchEventKinds.OVERFLOW) {
            LOGGER.warn("Asset watcher overflowed; a rescan may be needed");
            return;
        }
        Path name = ((WatchEvent<Path>) event).context();
        Path file = directory.resolve(name);
        if (isIgnored(file)) {
            return;
        }
        if (kind == StandardWatchEventKinds.ENTRY_CREATE && Files.isDirectory(file)) {
            try {
                register(file);
            } catch (IOException e) {
                LOGGER.warn("Could not watch new directory {}: {}", file, e.getMessage());
            }
            return;
        }
        String id = AssetId.canonical(assetsRoot, file);
        Kind change = kind == StandardWatchEventKinds.ENTRY_DELETE ? Kind.DELETED
                : kind == StandardWatchEventKinds.ENTRY_CREATE ? Kind.CREATED : Kind.MODIFIED;
        long now = System.currentTimeMillis();
        Long last = lastReportedMillis.put(id + ":" + change, now);
        if (last != null && now - last < DEBOUNCE_MILLIS) {
            return;
        }
        listener.onAssetChanged(id, change);
    }

    private boolean isIgnored(Path file) {
        String name = file.getFileName() == null ? "" : file.getFileName().toString();
        return name.equals(AssetDatabase.DB_FILE_NAME)
                || name.startsWith(".")
                || name.endsWith(".tmp")
                || file.toAbsolutePath().normalize().startsWith(assetsRoot.resolve(".thumbnails"));
    }
}

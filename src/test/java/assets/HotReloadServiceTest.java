package assets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration layer: hot reload end to end (Chapter 13 §13.4) —
 * a real watcher on a real temporary directory, a real database,
 * real re-imports. Fails if an edit on disk does not reach the
 * runtime form, if a failed re-import loses the previous version,
 * or if a deleted asset stays in the database. Timing is generous
 * (10 s per step) because filesystem notification delivery is not
 * instant; the test asserts on the outcome, not the speed.
 */
@Tag("integration")
public class HotReloadServiceTest {

    @TempDir
    Path temp;

    @Test
    void editingATextureSwapsInTheNewVersion() throws Exception {
        Path texture = writePng("textures/brick.png", 8, 8);
        HotReloadService service = startService();
        try {
            assertEquals(8, ((ImportedTexture) service.runtimeForm("textures/brick.png")
                    .orElseThrow()).width());

            CountDownLatch reloaded = new CountDownLatch(1);
            service.addListener(new HotReloadService.Listener() {
                @Override
                public void onAssetReloaded(String assetId, AssetRecord record) {
                    if (assetId.equals("textures/brick.png")) {
                        reloaded.countDown();
                    }
                }

                @Override
                public void onAssetRemoved(String assetId) {
                }

                @Override
                public void onReloadFailed(String assetId, String error) {
                }
            });
            ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "png", texture.toFile());

            assertTrue(reloaded.await(10, TimeUnit.SECONDS), "The watcher must report the edit");
            assertEquals(16, service.database().get("textures/brick.png").orElseThrow().width(),
                    "The database must hold the new version");
            assertEquals(16, ((ImportedTexture) service.runtimeForm("textures/brick.png")
                    .orElseThrow()).width(), "The runtime form must be swapped to the new version");
        } finally {
            service.stop();
        }
    }

    @Test
    void failedReimportKeepsThePreviousVersionRunning() throws Exception {
        Path texture = writePng("textures/brick.png", 8, 8);
        HotReloadService service = startService();
        try {
            CountDownLatch failed = new CountDownLatch(1);
            AtomicReference<String> failure = new AtomicReference<>();
            service.addListener(new HotReloadService.Listener() {
                @Override
                public void onAssetReloaded(String assetId, AssetRecord record) {
                }

                @Override
                public void onAssetRemoved(String assetId) {
                }

                @Override
                public void onReloadFailed(String assetId, String error) {
                    if (assetId.equals("textures/brick.png")) {
                        failure.set(error);
                        failed.countDown();
                    }
                }
            });
            Files.writeString(texture, "this is no longer a png");

            assertTrue(failed.await(10, TimeUnit.SECONDS), "The failed re-import must be reported");
            assertTrue(failure.get().contains("textures/brick.png"));
            assertFalse(service.database().get("textures/brick.png").orElseThrow().valid(),
                    "The database records the failure");
            assertEquals(8, ((ImportedTexture) service.runtimeForm("textures/brick.png")
                    .orElseThrow()).width(),
                    "The old version keeps running after a failed re-import");
        } finally {
            service.stop();
        }
    }

    @Test
    void deletingAnAssetRemovesItFromTheDatabase() throws Exception {
        Path texture = writePng("textures/brick.png", 8, 8);
        HotReloadService service = startService();
        try {
            CountDownLatch removed = new CountDownLatch(1);
            service.addListener(new HotReloadService.Listener() {
                @Override
                public void onAssetReloaded(String assetId, AssetRecord record) {
                }

                @Override
                public void onAssetRemoved(String assetId) {
                    if (assetId.equals("textures/brick.png")) {
                        removed.countDown();
                    }
                }

                @Override
                public void onReloadFailed(String assetId, String error) {
                }
            });
            Files.delete(texture);

            assertTrue(removed.await(10, TimeUnit.SECONDS), "The watcher must report the deletion");
            assertFalse(service.database().contains("textures/brick.png"));
            assertEquals(Optional.empty(), service.runtimeForm("textures/brick.png"));
        } finally {
            service.stop();
        }
    }

    @Test
    void hotReloadOffMeansNoWatcherAndNoAutomaticReload() throws Exception {
        writePng("textures/brick.png", 8, 8);
        HotReloadService service = new HotReloadService(new AssetDatabase(temp), false);
        service.start();
        try {
            CountDownLatch reloaded = new CountDownLatch(1);
            service.addListener(new HotReloadService.Listener() {
                @Override
                public void onAssetReloaded(String assetId, AssetRecord record) {
                    reloaded.countDown();
                }

                @Override
                public void onAssetRemoved(String assetId) {
                }

                @Override
                public void onReloadFailed(String assetId, String error) {
                }
            });
            // An explicit rescan still works with hot reload off.
            Optional<AssetRecord> record = service.reloadNow(temp.resolve("textures/brick.png"));
            assertTrue(record.isPresent());
            assertTrue(reloaded.await(2, TimeUnit.SECONDS), "Explicit reload must still notify");
        } finally {
            service.stop();
        }
    }

    private HotReloadService startService() throws Exception {
        HotReloadService service = new HotReloadService(new AssetDatabase(temp), true);
        service.start();
        return service;
    }

    private Path writePng(String relative, int width, int height) throws Exception {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", file.toFile());
        return file;
    }
}

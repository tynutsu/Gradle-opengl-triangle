package editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import assets.AssetWatcher;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration layer: the acceptance criterion "write a thumbnail
 * — no re-import is triggered". A real watcher reports a real
 * asset change, and stays silent for a thumbnail write. Timing
 * sensitive by nature (the watcher polls every 200 ms), so it
 * lives in the integration layer, not the unit layer.
 */
@Tag("integration")
public class ThumbnailWatcherTest {

    @Test
    void thumbnailWriteDoesNotTriggerTheWatcher(@TempDir Path temp) throws Exception {
        Path texture = temp.resolve("textures/brick.png");
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.GREEN);
        graphics.fillRect(0, 0, 64, 64);
        graphics.dispose();
        Files.createDirectories(texture.getParent());
        ImageIO.write(image, "png", texture.toFile());

        List<String> events = new ArrayList<>();
        CountDownLatch realChange = new CountDownLatch(1);
        AssetWatcher watcher = new AssetWatcher(temp, (assetId, kind) -> {
            events.add(assetId + ":" + kind);
            if (assetId.equals("textures/brick.png")) {
                realChange.countDown();
            }
        });
        watcher.start();
        try {
            // Positive control: changing the real asset is reported.
            graphics = image.createGraphics();
            graphics.setColor(Color.YELLOW);
            graphics.fillRect(0, 0, 64, 64);
            graphics.dispose();
            ImageIO.write(image, "png", texture.toFile());
            assertTrue(realChange.await(3, TimeUnit.SECONDS),
                    "The watcher should report the real asset change, got " + events);
            // Let trailing events for that one write flush (the
            // watcher debounces per path+kind, so a single write
            // can still deliver a second event a cycle later);
            // only then is the list a clean baseline.
            Thread.sleep(700);
            events.clear();
            // The thumbnail write must not be reported.
            ThumbnailCache cache = new ThumbnailCache(temp);
            cache.ensure("textures/brick.png");
            Thread.sleep(700);
            assertTrue(events.isEmpty(),
                    "A thumbnail write must not trigger the watcher, got " + events);
        } finally {
            watcher.stop();
        }
    }
}

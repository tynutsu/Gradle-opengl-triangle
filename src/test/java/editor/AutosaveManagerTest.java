package editor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import scene.Entity;
import scene.MeshRenderer;
import scene.Scene;
import scene.SceneSerializer;
import scene.Transform;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the autosave manager (Chapter 04 §4.5) — a clock
 * drives time, so no test waits five minutes. Fails if a dirty
 * scene is not autosaved on schedule, a clean one is, or the
 * autosave is not recoverable.
 */
@Tag("unit")
public class AutosaveManagerTest {

    /** A clock the test moves by hand. */
    private static final class TestClock extends Clock {
        private Instant now;

        TestClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private static Scene scene() {
        Scene scene = new Scene("Autosave");
        Entity entity = scene.createEntity("Cube");
        scene.addComponent(entity, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(entity, new MeshRenderer("primitive:cube"));
        return scene;
    }

    @Test
    void dirtySceneIsAutosavedAtMostOncePerInterval(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("room.scene.json");
        new SceneSerializer().save(scene(), scenePath);
        TestClock clock = new TestClock(Instant.parse("2026-12-06T00:00:00Z"));
        AutosaveManager autosave = new AutosaveManager(new SceneSerializer(), clock, 5);
        Optional<Path> first = autosave.maybeAutosave(scene(), scenePath, true);
        assertTrue(first.isPresent());
        assertTrue(Files.exists(first.get()));
        assertEquals(AutosaveManager.autosavePathFor(scenePath), first.get());

        assertTrue(autosave.maybeAutosave(scene(), scenePath, true).isEmpty(),
                "A second tick inside the interval must not write again");
        clock.advance(Duration.ofMinutes(4));
        assertTrue(autosave.maybeAutosave(scene(), scenePath, true).isEmpty(),
                "Four minutes is still inside the interval");
        clock.advance(Duration.ofMinutes(2));
        assertTrue(autosave.maybeAutosave(scene(), scenePath, true).isPresent(),
                "Six minutes after the last write, it writes again");
    }

    @Test
    void cleanSceneNeverAutosaves(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("room.scene.json");
        new SceneSerializer().save(scene(), scenePath);
        AutosaveManager autosave = new AutosaveManager(new SceneSerializer(),
                Clock.systemUTC(), 5);
        assertTrue(autosave.maybeAutosave(scene(), scenePath, false).isEmpty());
        assertFalse(AutosaveManager.hasAutosave(scenePath));
    }

    @Test
    void zeroIntervalDisablesAutosave(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("room.scene.json");
        new SceneSerializer().save(scene(), scenePath);
        AutosaveManager autosave = new AutosaveManager(new SceneSerializer(),
                Clock.systemUTC(), 0);
        assertTrue(autosave.maybeAutosave(scene(), scenePath, true).isEmpty());
        assertFalse(AutosaveManager.hasAutosave(scenePath));
    }

    @Test
    void autosaveIsNewerThanTheSceneUntilTheSceneIsSavedAgain(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("room.scene.json");
        Scene first = scene();
        new SceneSerializer().save(first, scenePath);
        AutosaveManager autosave = new AutosaveManager(new SceneSerializer(),
                Clock.systemUTC(), 5);
        autosave.maybeAutosave(first, scenePath, true);
        assertTrue(AutosaveManager.autosaveNewerThanScene(scenePath));
        // Saving the scene again makes it newer than the autosave.
        Thread.sleep(5);
        new SceneSerializer().save(first, scenePath);
        assertFalse(AutosaveManager.autosaveNewerThanScene(scenePath));
    }

    @Test
    void autosaveRoundTripsTheScene(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("room.scene.json");
        Scene original = scene();
        new SceneSerializer().save(original, scenePath);
        AutosaveManager autosave = new AutosaveManager(new SceneSerializer(),
                Clock.systemUTC(), 5);
        autosave.maybeAutosave(original, scenePath, true);
        Scene restored = autosave.loadAutosave(scenePath);
        assertEquals(1, restored.entityCount());
        assertEquals("Cube", restored.nameOf(restored.entities().get(0)));
        assertEquals(new Vec3(1, 2, 3), restored.getComponent(restored.entities().get(0),
                Transform.class).position());
    }

    @Test
    void discardRemovesTheAutosave(@TempDir Path temp) throws Exception {
        Path scenePath = temp.resolve("room.scene.json");
        new SceneSerializer().save(scene(), scenePath);
        AutosaveManager autosave = new AutosaveManager(new SceneSerializer(),
                Clock.systemUTC(), 5);
        autosave.maybeAutosave(scene(), scenePath, true);
        assertTrue(AutosaveManager.hasAutosave(scenePath));
        AutosaveManager.discard(scenePath);
        assertFalse(AutosaveManager.hasAutosave(scenePath));
        // Discarding twice is fine.
        AutosaveManager.discard(scenePath);
    }
}

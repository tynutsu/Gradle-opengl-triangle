package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import scene.Entity;
import scene.Scene;
import scene.SceneSerializer;
import scene.Transform;
import scene.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the audio parts of the scene format
 * (Chapter 05 §5.3, §5.5). An AudioSource round-trips
 * through the serializer with every field; the scene-level
 * {@code "audio"} block round-trips the reverb preset; an
 * unknown preset falls back to "none" and an unknown bus is
 * a load failure, never silent corruption.
 */
@Tag("unit")
public class AudioSceneTest {

    private static final SceneSerializer SERIALIZER = new SceneSerializer();

    private static Scene sceneWithSource() {
        Scene scene = new Scene("Audio Scene");
        scene.setAudioReverbPreset("hall");
        Entity entity = scene.createEntity("Lantern");
        scene.addComponent(entity, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(entity, new AudioSource("audio/ambient/lantern-hum.ogg",
                0.8f, 1.1f, true, true, true, 1f, 12f, 0.7f, AudioBus.AMBIENT, 0f));
        return scene;
    }

    @Test
    void audioSourceRoundTrips() throws Exception {
        Scene loaded = SERIALIZER.fromJson(SERIALIZER.toJson(sceneWithSource()));
        assertEquals("hall", loaded.audioReverbPreset());
        Entity entity = loaded.entitiesWith(AudioSource.class).get(0);
        AudioSource source = loaded.getComponent(entity, AudioSource.class);
        assertEquals(new AudioSource("audio/ambient/lantern-hum.ogg",
                0.8f, 1.1f, true, true, true, 1f, 12f, 0.7f, AudioBus.AMBIENT, 0f), source);
    }

    @Test
    void audioBlockWrittenOnlyWhenPresetSet() throws Exception {
        Scene scene = new Scene("Plain");
        assertEquals("none", scene.audioReverbPreset());
        assertFalse(SERIALIZER.toJson(scene).contains("reverbPreset"));
        scene.setAudioReverbPreset("corridor");
        assertTrue(SERIALIZER.toJson(scene).contains("\"reverbPreset\" : \"corridor\""));
    }

    @Test
    void unknownPresetFallsBackToNone() {
        assertEquals(ReverbPreset.NONE, ReverbPreset.fromName("cathedral"));
        assertEquals(ReverbPreset.NONE, ReverbPreset.fromName(null));
        assertEquals(ReverbPreset.NONE, ReverbPreset.fromName(""));
        assertEquals(ReverbPreset.HALL, ReverbPreset.fromName("HALL"));
    }

    @Test
    void unknownBusIsALoadFailure() {
        assertThrows(scene.SceneLoadException.class, () -> SERIALIZER.fromJson("""
                {"format": "engine-scene", "formatVersion": 1, "name": "Bad",
                 "entities": [{"id": 1, "name": "E", "components": {
                   "AudioSource": {"clip": "audio/sfx/test-tone.wav", "bus": "LOUD"}}}]}
                """));
    }

    @Test
    void defaultsApplyWhenFieldsMissing() throws Exception {
        Scene loaded = SERIALIZER.fromJson("""
                {"format": "engine-scene", "formatVersion": 1, "name": "Defaults",
                 "entities": [{"id": 1, "name": "E", "components": {
                   "AudioSource": {"clip": "audio/sfx/test-tone.wav"}}}]}
                """);
        AudioSource source = loaded.getComponent(
                loaded.entitiesWith(AudioSource.class).get(0), AudioSource.class);
        assertEquals(new AudioSource("audio/sfx/test-tone.wav"), source);
    }

    @Test
    void lanternHallAudioSceneLoads(@TempDir Path temp) throws Exception {
        Path sceneFile = Paths.get("assets", "scenes", "lantern-hall-audio.scene.json");
        assertTrue(Files.exists(sceneFile));
        Scene scene = SERIALIZER.load(sceneFile);
        assertEquals("Lantern Hall — Audio", scene.name());
        assertEquals("hall", scene.audioReverbPreset());
        // Nine entities from the audio phase, plus the
        // isometric camera (Chapter 15 §15.8: the hall carries
        // a first-person camera and an isometric one).
        assertEquals(10, scene.entityCount());
        // Three lantern hums, the door creak and the shadow drone.
        assertEquals(5, scene.entitiesWith(AudioSource.class).size());
        // The shipped scene file is in canonical form (the
        // serializer's own output): saving the loaded scene
        // reproduces the file byte for byte, and a second
        // round-trip is byte-identical too.
        Path first = temp.resolve("first.scene.json");
        Path second = temp.resolve("second.scene.json");
        SERIALIZER.save(scene, first);
        assertEquals(Files.readString(sceneFile), Files.readString(first));
        Scene reloaded = SERIALIZER.load(first);
        SERIALIZER.save(reloaded, second);
        assertEquals(Files.readString(first), Files.readString(second));
    }
}

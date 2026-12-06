package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import scene.Camera;
import scene.Entity;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration layer: the audio system over a scene
 * (Chapter 05 §5.3, §5.10). Three spatial sources at 1 m,
 * 6 m and 11 m from the listener play at the gains the
 * distance curve predicts; moving the listener moves the
 * gains; Play starts playOnAwake sources, Stop silences
 * them, a removed entity's voice stops, and a one-shot
 * plays once — never once per frame.
 */
@Tag("integration")
public class AudioSystemTest {

    private static final Path ASSETS = Paths.get("assets");
    private static final String HUM = "audio/ambient/lantern-hum.ogg";
    private static final String TONE = "audio/sfx/test-tone.wav";
    private static final float EPSILON = 1e-4f;

    private static AudioSource humAt(float x) {
        return new AudioSource(HUM, 1f, 1f, true, true, true, 1f, 12f, 1f, AudioBus.AMBIENT, 0f);
    }

    private static Scene sceneWithSources(float... distances) {
        Scene scene = new Scene("Audio");
        Entity camera = scene.createEntity("Main Camera");
        scene.addComponent(camera, new Camera());
        scene.addComponent(camera, new Transform(new Vec3(0, 1.6f, 0), Vec3.ZERO, Vec3.ONE));
        for (int i = 0; i < distances.length; i++) {
            Entity entity = scene.createEntity("Lantern_" + i);
            scene.addComponent(entity, new Transform(
                    new Vec3(distances[i], 1.6f, 0), Vec3.ZERO, Vec3.ONE));
            scene.addComponent(entity, humAt(distances[i]));
        }
        return scene;
    }

    private static List<Float> gains(NullAudioBackend backend) {
        return backend.sourceHandles().stream()
                .map(h -> backend.sourceState(h).gain)
                .sorted()
                .toList();
    }

    private static void tick(AudioSystem system, AudioManager manager, Scene scene, float dt) {
        // The transform system first (world matrices current),
        // then the audio system, then the manager's tick.
        new scene.TransformSystem().update(scene, dt);
        system.update(scene, dt);
        manager.flush();
        manager.update(dt);
        manager.flush();
    }

    @Test
    void threeSourcesFollowDistanceCurve() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        AudioSystem system = new AudioSystem(manager);
        Scene scene = sceneWithSources(1f, 6f, 11f);
        system.startPlay();
        tick(system, manager, scene, 0.05f);
        List<Float> gains = gains(backend);
        assertEquals(3, gains.size());
        // master 0.8 × ambient 0.7 × attenuation: 1 m → 1,
        // 6 m → 1/6, 11 m → 1/11.
        assertEquals(0.8f * 0.7f * 1f, gains.get(2), EPSILON);
        assertEquals(0.8f * 0.7f * (1f / 6f), gains.get(1), EPSILON);
        assertEquals(0.8f * 0.7f * (1f / 11f), gains.get(0), EPSILON);
        system.stopPlay();
        manager.shutdown();
    }

    @Test
    void movingListenerMovesGains() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        AudioSystem system = new AudioSystem(manager);
        Scene scene = sceneWithSources(1f, 6f, 11f);
        system.startPlay();
        tick(system, manager, scene, 0.05f);
        // Walk the camera 5 m towards the far sources: the
        // 1 m source is now 4 m away, the 6 m source is 1 m
        // away, the 11 m source is 6 m away.
        Entity camera = scene.entitiesWith(Camera.class).get(0);
        scene.addComponent(camera, new Transform(new Vec3(5, 1.6f, 0), Vec3.ZERO, Vec3.ONE));
        tick(system, manager, scene, 0.05f);
        List<Float> gains = gains(backend);
        assertEquals(3, gains.size());
        assertEquals(0.8f * 0.7f * 1f, gains.get(2), EPSILON);
        assertEquals(0.8f * 0.7f * 0.25f, gains.get(1), EPSILON);
        assertEquals(0.8f * 0.7f * (1f / 6f), gains.get(0), EPSILON);
        system.stopPlay();
        manager.shutdown();
    }

    @Test
    void listenerFollowsMainCamera() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        AudioSystem system = new AudioSystem(manager);
        Scene scene = sceneWithSources(1f);
        system.startPlay();
        tick(system, manager, scene, 0.05f);
        float[] listener = backend.listener();
        assertEquals(0f, listener[0], EPSILON);
        assertEquals(1.6f, listener[1], EPSILON);
        assertEquals(0f, listener[2], EPSILON);
        assertEquals(-1f, listener[5], EPSILON);
        system.stopPlay();
        manager.shutdown();
    }

    @Test
    void silentWhileEditingLoudWhilePlaying() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        AudioSystem system = new AudioSystem(manager);
        Scene scene = sceneWithSources(1f);
        tick(system, manager, scene, 0.05f);
        assertEquals(0, manager.activeVoiceCount());
        system.startPlay();
        tick(system, manager, scene, 0.05f);
        assertEquals(1, manager.activeVoiceCount());
        system.stopPlay();
        manager.flush();
        assertEquals(0, manager.activeVoiceCount());
        manager.shutdown();
    }

    @Test
    void destroyedEntityVoiceStops() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        AudioSystem system = new AudioSystem(manager);
        Scene scene = sceneWithSources(1f, 6f);
        system.startPlay();
        tick(system, manager, scene, 0.05f);
        assertEquals(2, manager.activeVoiceCount());
        Entity far = scene.entitiesWith(AudioSource.class).get(1);
        scene.destroyEntity(far);
        tick(system, manager, scene, 0.05f);
        assertEquals(1, manager.activeVoiceCount());
        system.stopPlay();
        manager.shutdown();
    }

    @Test
    void nonPlayOnAwakeDoesNotStart() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        AudioSystem system = new AudioSystem(manager);
        Scene scene = new Scene("Audio");
        Entity camera = scene.createEntity("Main Camera");
        scene.addComponent(camera, new Camera());
        scene.addComponent(camera, new Transform(new Vec3(0, 1.6f, 0), Vec3.ZERO, Vec3.ONE));
        Entity door = scene.createEntity("Door");
        scene.addComponent(door, new Transform(new Vec3(2, 1.6f, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(door, new AudioSource("audio/sfx/door-creak.wav",
                1f, 1f, false, true, false, 1f, 30f, 1f, AudioBus.SFX, 0f));
        system.startPlay();
        tick(system, manager, scene, 0.05f);
        tick(system, manager, scene, 0.05f);
        assertEquals(0, manager.activeVoiceCount());
        system.stopPlay();
        manager.shutdown();
    }

    @Test
    void oneShotPlaysOnceNotEveryFrame() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager manager = AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
        AudioSystem system = new AudioSystem(manager);
        Scene scene = new Scene("Audio");
        Entity camera = scene.createEntity("Main Camera");
        scene.addComponent(camera, new Camera());
        scene.addComponent(camera, new Transform(new Vec3(0, 1.6f, 0), Vec3.ZERO, Vec3.ONE));
        Entity chime = scene.createEntity("Chime");
        scene.addComponent(chime, new Transform(new Vec3(1, 1.6f, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(chime, new AudioSource(TONE,
                1f, 1f, false, true, true, 1f, 30f, 1f, AudioBus.SFX, 0f));
        system.startPlay();
        // The tone is 0.5 s: ten 0.1 s frames play it out and
        // past it. It must sound once, not ten times.
        for (int i = 0; i < 10; i++) {
            tick(system, manager, scene, 0.1f);
        }
        assertEquals(0, manager.activeVoiceCount());
        assertEquals(1, backend.calls().stream()
                .filter(call -> call.startsWith("playSource")).count());
        system.stopPlay();
        manager.shutdown();
    }
}

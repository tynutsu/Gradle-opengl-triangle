package audio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import scene.Camera;
import scene.Entity;
import scene.Mat4;
import scene.Scene;
import scene.System;
import scene.Transform;
import scene.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The audio system (Chapter 05 §5.3): the scene system that
 * drives {@link AudioSource} components. Once per frame it
 * starts {@code playOnAwake} sources, keeps every playing
 * source's position in sync with its entity's world position,
 * and stops sources whose entity has left the scene. It runs
 * after the transform system, so world positions are current.
 *
 * <p>Play mode (Chapter 04 §4.7): {@link #startPlay} starts
 * the scene's {@code playOnAwake} sources when Play begins,
 * and {@link #stopPlay} stops every voice the system started
 * when Play stops — the game camera hears the scene, the
 * editor does not hear it while editing.</p>
 */
public final class AudioSystem implements System {

    private static final Logger LOGGER = LoggerFactory.getLogger(AudioSystem.class);

    private final AudioManager manager;
    /** Entity id → voice handle, for the voices this system started. */
    private final Map<Long, Integer> voices = new HashMap<>();
    /**
     * Entity ids whose voice has been observed playing at least
     * once. A voice started last frame reports "not playing"
     * until the audio thread runs the start command — without
     * this set, a one-shot would be restarted every frame.
     */
    private final Set<Long> confirmedPlaying = new HashSet<>();
    /**
     * Entity ids whose one-shot has already played. A finished
     * one-shot leaves {@link #voices}, and without this set the
     * next frame would see an unstarted playOnAwake source and
     * play it again — a door creak that creaks forever.
     */
    private final Set<Long> playedOneShots = new HashSet<>();
    private boolean playMode;

    public AudioSystem(AudioManager manager) {
        if (manager == null) {
            throw new IllegalArgumentException("The audio system needs an AudioManager");
        }
        this.manager = manager;
    }

    /** The manager this system drives. */
    public AudioManager manager() {
        return manager;
    }

    /** Starts Play: playOnAwake sources begin. */
    public void startPlay() {
        playMode = true;
    }

    /** Stops Play: every voice this system started is stopped. */
    public void stopPlay() {
        playMode = false;
        for (int handle : new HashSet<>(voices.values())) {
            manager.stop(handle);
        }
        voices.clear();
        confirmedPlaying.clear();
        playedOneShots.clear();
    }

    @Override
    public void update(Scene scene, float deltaTime) {
        if (!playMode) {
            return;
        }
        setListenerFromCamera(scene);
        Set<Long> alive = new HashSet<>();
        for (Entity entity : scene.entitiesWith(AudioSource.class)) {
            AudioSource source = scene.getComponent(entity, AudioSource.class);
            Transform transform = scene.getComponent(entity, Transform.class);
            if (source == null) {
                continue;
            }
            alive.add(entity.id);
            Vec3 position = transform == null ? Vec3.ZERO : transform.worldPosition();
            Integer handle = voices.get(entity.id);
            if (handle == null) {
                if (!source.playOnAwake() || playedOneShots.contains(entity.id)) {
                    continue;
                }
                int started = manager.play(source.clipAssetId(), paramsFor(source, position));
                voices.put(entity.id, started);
                LOGGER.debug("Audio source '{}' started on entity '{}' (handle {})",
                        source.clipAssetId(), scene.nameOf(entity), started);
            } else if (manager.isPlaying(handle)) {
                confirmedPlaying.add(entity.id);
            } else if (confirmedPlaying.contains(entity.id)) {
                // A voice that was playing and now is not: a
                // finished one-shot, or a looping voice the
                // budget stole. A loop restarts while its entity
                // still carries the source; a one-shot is done
                // — it must not play again until the next Play.
                confirmedPlaying.remove(entity.id);
                if (source.loop()) {
                    int restarted = manager.play(source.clipAssetId(), paramsFor(source, position));
                    voices.put(entity.id, restarted);
                } else {
                    voices.remove(entity.id);
                    playedOneShots.add(entity.id);
                }
            }
        }
        for (long entityId : new HashSet<>(voices.keySet())) {
            if (!alive.contains(entityId) || scene.getEntity(entityId) == null) {
                manager.stop(voices.remove(entityId));
            }
        }
    }

    /**
     * The listener is the game camera's ears: its position and
     * orientation come from the scene's main camera (or first
     * camera), falling back to the {@code PlayerStart} marker
     * when the scene has no camera — the same rule
     * {@link editor.PlayMode#gameCamera} uses — and to a
     * standing default (0, 1.6, 0) facing −Z when neither
     * exists. Velocity is zero: nothing moves the camera yet
     * (input arrives in Chapter 06, Issue 15), so Doppler has
     * no relative motion to work with.
     */
    private void setListenerFromCamera(Scene scene) {
        Entity cameraEntity = null;
        for (Entity entity : scene.entitiesWith(Camera.class)) {
            Camera camera = scene.getComponent(entity, Camera.class);
            if (camera != null && camera.isMain()) {
                cameraEntity = entity;
                break;
            }
            if (cameraEntity == null) {
                cameraEntity = entity;
            }
        }
        if (cameraEntity == null) {
            for (Entity entity : scene.entities()) {
                if ("PlayerStart".equals(scene.nameOf(entity))) {
                    cameraEntity = entity;
                    break;
                }
            }
        }
        Vec3 position = new Vec3(0, 1.6f, 0);
        Vec3 forward = new Vec3(0, 0, -1);
        Vec3 up = new Vec3(0, 1, 0);
        if (cameraEntity != null) {
            Transform transform = scene.getComponent(cameraEntity, Transform.class);
            if (transform != null) {
                Mat4 world = transform.worldMatrix();
                position = world.transformPoint(Vec3.ZERO);
                forward = world.transformDirection(new Vec3(0, 0, -1)).normalised();
                up = world.transformDirection(new Vec3(0, 1, 0)).normalised();
            }
        }
        manager.setListener(position, forward, up, Vec3.ZERO);
    }

    private AudioManager.AudioPlayParams paramsFor(AudioSource source, Vec3 position) {
        return new AudioManager.AudioPlayParams(source.bus(), source.volume(), source.pitch(),
                source.loop(), source.spatial(), position, Vec3.ZERO,
                source.minDistance(), source.maxDistance(), source.rolloff());
    }
}

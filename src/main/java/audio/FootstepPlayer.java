package audio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import scene.Vec3;

import java.util.List;
import java.util.Random;

/**
 * Footsteps (Chapter 05 §5.9, Chapter 06): the player
 * controller fires one step event per stride, and this
 * class plays a footstep from it — a random pick from
 * {@code sfx/footstep-01..04.wav} at a pitch of 0.9–1.1,
 * spatial, on the SFX bus, at the player's position. The
 * random-pick / pitch-±10% rule is the controller's job
 * (docs/audio.md); this class is where it lives, so the
 * controller itself stays audio-free.
 *
 * <p>The collect chime's rising pitch and the door creak
 * on open are gameplay triggers (Chapter 10 scripting) and
 * deliberately not here.
 */
public final class FootstepPlayer {

    private static final Logger LOGGER = LoggerFactory.getLogger(FootstepPlayer.class);

    /** The footstep clips, picked at random. */
    public static final List<String> FOOTSTEP_CLIPS = List.of(
            "audio/sfx/footstep-01.wav",
            "audio/sfx/footstep-02.wav",
            "audio/sfx/footstep-03.wav",
            "audio/sfx/footstep-04.wav");

    private final AudioManager manager;
    private final Random random;
    /** The clip the most recent step played (for tests). */
    private String lastClip;

    /** A footstep player over an audio manager (a seeded random for tests). */
    public FootstepPlayer(AudioManager manager, Random random) {
        if (manager == null || random == null) {
            throw new IllegalArgumentException("Footsteps need an AudioManager and a Random");
        }
        this.manager = manager;
        this.random = random;
    }

    /** A footstep player with an unseeded random. */
    public FootstepPlayer(AudioManager manager) {
        this(manager, new Random());
    }

    /**
     * Plays one footstep at the player's position: a random
     * clip, pitch 0.9–1.1, SFX bus, spatial, 1 m / 12 m.
     * Returns the voice handle, or −1 when the manager is
     * silent (null-device fallback).
     */
    public int playStep(Vec3 position) {
        String clip = FOOTSTEP_CLIPS.get(random.nextInt(FOOTSTEP_CLIPS.size()));
        lastClip = clip;
        float pitch = 0.9f + random.nextFloat() * 0.2f;
        int handle = manager.play(clip, new AudioManager.AudioPlayParams(
                AudioBus.SFX, 0.7f, pitch, false, true, position, Vec3.ZERO, 1f, 12f, 1f));
        LOGGER.debug("Footstep {} at pitch {} (handle {})", clip, pitch, handle);
        return handle;
    }

    /** The clip the most recent step played, or null when no step has played yet. */
    public String lastClip() {
        return lastClip;
    }
}

package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import scene.Vec3;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: footsteps (Chapter 05 §5.9, Chapter 06) —
 * one step event plays one footstep: a random clip from
 * the four, pitch 0.9–1.1, on the SFX bus, spatial, at
 * the player's position.
 */
@Tag("unit")
public class FootstepPlayerTest {

    private static final Path ASSETS = Paths.get("assets");

    private static AudioManager manager(NullAudioBackend backend) {
        return AudioManager.createForTest(backend, new AudioSettings(), ASSETS);
    }

    @Test
    void stepPlaysASpatialSfxVoiceAtThePlayer() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager audio = manager(backend);
        FootstepPlayer footsteps = new FootstepPlayer(audio, new Random(7));
        int handle = footsteps.playStep(new Vec3(1, 1.6f, 2));
        audio.flush();
        assertTrue(handle >= 0);
        assertTrue(audio.isPlaying(handle));
        assertEquals(1, audio.activeVoiceCount());
        // One update applies the mixer's gain (bus volume ×
        // source volume × distance attenuation from the
        // default listener at the origin): audible, and below
        // the unattenuated 0.7.
        audio.update(0.1f);
        audio.flush();
        NullAudioBackend.SourceState state = backend.sourceState(handle);
        assertTrue(state.gain > 0 && state.gain < 0.7f, "gain should be attenuated, was " + state.gain);
        assertTrue(state.pitch >= 0.9f && state.pitch <= 1.1f);
        assertEquals(1f, state.x, 1e-4f);
        assertEquals(1.6f, state.y, 1e-4f);
        assertEquals(2f, state.z, 1e-4f);
        audio.shutdown();
    }

    @Test
    void randomPickCoversMoreThanOneClip() {
        NullAudioBackend backend = new NullAudioBackend();
        AudioManager audio = manager(backend);
        FootstepPlayer footsteps = new FootstepPlayer(audio, new Random(42));
        Set<String> clips = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            footsteps.playStep(Vec3.ZERO);
            clips.add(footsteps.lastClip());
        }
        audio.flush();
        assertTrue(clips.size() > 1, "40 steps should use more than one footstep clip, got " + clips);
        assertTrue(FootstepPlayer.FOOTSTEP_CLIPS.containsAll(clips));
        audio.shutdown();
    }
}

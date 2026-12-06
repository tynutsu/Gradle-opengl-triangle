package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: loading clips (Chapter 05 §5.7, §5.10). WAV and
 * OGG decode, stereo positional clips are downmixed to mono
 * with a WARN, clips are resampled to the device rate, and a
 * corrupt file is a named failure — the game continues without
 * that clip, never a crash.
 */
@Tag("unit")
public class AudioClipLoaderTest {

    private static final Path ASSETS = Paths.get("assets");

    /** A minimal PCM WAV writer, so tests do not depend on shipped assets for edge cases. */
    static byte[] wavBytes(int sampleRate, int channels, short[] pcm) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int dataBytes = pcm.length * 2;
        out.write("RIFF".getBytes());
        writeInt(out, 36 + dataBytes);
        out.write("WAVE".getBytes());
        out.write("fmt ".getBytes());
        writeInt(out, 16);
        writeShort(out, 1); // PCM
        writeShort(out, channels);
        writeInt(out, sampleRate);
        writeInt(out, sampleRate * channels * 2);
        writeShort(out, channels * 2);
        writeShort(out, 16);
        out.write("data".getBytes());
        writeInt(out, dataBytes);
        for (short sample : pcm) {
            writeShort(out, sample);
        }
        return out.toByteArray();
    }

    private static void writeInt(ByteArrayOutputStream out, int value) {
        out.write(value & 0xFF);
        out.write((value >> 8) & 0xFF);
        out.write((value >> 16) & 0xFF);
        out.write((value >> 24) & 0xFF);
    }

    private static void writeShort(ByteArrayOutputStream out, int value) {
        out.write(value & 0xFF);
        out.write((value >> 8) & 0xFF);
    }

    static short[] sine(int sampleRate, double freqHz, double seconds, double amplitude) {
        int frames = (int) (seconds * sampleRate);
        short[] pcm = new short[frames];
        for (int i = 0; i < frames; i++) {
            pcm[i] = (short) (amplitude * Short.MAX_VALUE
                    * Math.sin(2 * Math.PI * freqHz * i / sampleRate));
        }
        return pcm;
    }

    @Test
    void loadsShippedTestTone() throws Exception {
        AudioClipLoader loader = new AudioClipLoader(ASSETS, 44100);
        AudioClip clip = loader.load("audio/sfx/test-tone.wav", ASSETS.resolve("audio/sfx/test-tone.wav"), false);
        assertEquals("audio/sfx/test-tone.wav", clip.assetId());
        assertEquals("wav", clip.format());
        assertEquals(44100, clip.sampleRate());
        assertEquals(1, clip.channels());
        assertEquals(0.5f, clip.durationSeconds(), 0.001f);
        assertFalse(clip.streamed());
    }

    @Test
    void loadsShippedOggFullyWhenShort() throws Exception {
        AudioClipLoader loader = new AudioClipLoader(ASSETS, 44100);
        AudioClip clip = loader.load("audio/ambient/lantern-hum.ogg",
                ASSETS.resolve("audio/ambient/lantern-hum.ogg"), false);
        assertEquals("ogg", clip.format());
        assertEquals(2.0f, clip.durationSeconds(), 0.05f);
        assertFalse(clip.streamed());
    }

    @Test
    void longOggIsStreamedNotLoaded() throws Exception {
        // The streaming decision lives in the manager, not the
        // loader: the loader always decodes, the manager streams
        // a clip that is long (or large) instead of keeping it.
        AudioManager manager = AudioManager.createForTest(
                new NullAudioBackend(), new AudioSettings(), ASSETS);
        AudioClip clip = manager.loadClip("audio/music/menu-theme.ogg", false);
        assertTrue(clip.streamed());
        assertEquals(8.0f, clip.durationSeconds(), 0.05f);
        assertEquals(0, clip.pcm().length);
        manager.shutdown();
    }

    @Test
    void stereoPositionalDownmixedToMono(@TempDir Path temp) throws Exception {
        short[] stereo = new short[4410 * 2];
        short[] mono = sine(44100, 440, 0.1, 0.5);
        for (int i = 0; i < mono.length; i++) {
            stereo[2 * i] = mono[i];
            stereo[2 * i + 1] = mono[i];
        }
        Path file = temp.resolve("stereo.wav");
        Files.write(file, wavBytes(44100, 2, stereo));
        AudioClipLoader loader = new AudioClipLoader(temp, 44100);
        AudioClip clip = loader.load("stereo.wav", file, true);
        assertEquals(1, clip.channels());
        assertEquals(mono.length, clip.pcm().length);
    }

    @Test
    void stereoNonPositionalStaysStereo(@TempDir Path temp) throws Exception {
        short[] stereo = new short[4410 * 2];
        short[] mono = sine(44100, 440, 0.1, 0.5);
        for (int i = 0; i < mono.length; i++) {
            stereo[2 * i] = mono[i];
            stereo[2 * i + 1] = mono[i];
        }
        Path file = temp.resolve("stereo.wav");
        Files.write(file, wavBytes(44100, 2, stereo));
        AudioClipLoader loader = new AudioClipLoader(temp, 44100);
        AudioClip clip = loader.load("stereo.wav", file, false);
        assertEquals(2, clip.channels());
    }

    @Test
    void resamplesToDeviceRate(@TempDir Path temp) throws Exception {
        Path file = temp.resolve("low.wav");
        Files.write(file, wavBytes(22050, 1, sine(22050, 440, 0.1, 0.5)));
        AudioClipLoader loader = new AudioClipLoader(temp, 44100);
        AudioClip clip = loader.load("low.wav", file, false);
        assertEquals(44100, clip.sampleRate());
        assertEquals(0.1f, clip.durationSeconds(), 0.001f);
    }

    @Test
    void corruptOggIsANamedFailure(@TempDir Path temp) {
        Path file = temp.resolve("bad.ogg");
        assertThrows(AudioLoadException.class, () -> {
            Files.write(file, "this is not an OGG file".getBytes());
            new AudioClipLoader(temp, 44100).load("bad.ogg", file, false);
        });
    }

    @Test
    void missingFileIsANamedFailure(@TempDir Path temp) {
        assertThrows(AudioLoadException.class, () ->
                new AudioClipLoader(temp, 44100).load("nope.wav", temp.resolve("nope.wav"), false));
    }

    @Test
    void zeroDurationRejected(@TempDir Path temp) {
        assertThrows(AudioLoadException.class, () -> {
            Path file = temp.resolve("empty.wav");
            Files.write(file, wavBytes(44100, 1, new short[0]));
            new AudioClipLoader(temp, 44100).load("empty.wav", file, false);
        });
    }

    @Test
    void shouldStreamThresholds() {
        assertFalse(AudioClipLoader.shouldStream(5f, 100));
        assertTrue(AudioClipLoader.shouldStream(5.1f, 100));
        assertTrue(AudioClipLoader.shouldStream(1f, 1024 * 1024 + 1));
    }

    @Test
    void streamedClipMustBeOgg(@TempDir Path temp) {
        assertThrows(AudioLoadException.class, () -> {
            Path file = temp.resolve("long.wav");
            Files.write(file, wavBytes(44100, 1, sine(44100, 440, 6.0, 0.5)));
            new AudioClipLoader(temp, 44100).loadStreamed("long.wav", file);
        });
    }
}

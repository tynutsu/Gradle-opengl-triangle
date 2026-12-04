package assets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the audio importer (Chapter 13 §13.3, Chapter 05).
 * WAV files are generated with the JDK's sampled-audio support;
 * the OGG file is built byte by byte (two OggS pages: a Vorbis
 * identification header, then a page with granule 44100). Fails if
 * a corrupt clip loads anyway, if a zero-duration clip is
 * accepted, or if a stereo positional clip is not flagged for
 * downmix.
 */
@Tag("unit")
public class AudioImporterTest {

    @TempDir
    Path temp;

    @Test
    void validMonoWavImportsWithDuration() throws Exception {
        Path file = writeWav("audio/sfx/click.wav", 1, 8000, 8000);
        ImportedAudio imported = AudioImporter.importFile(temp, file);
        assertEquals("audio/sfx/click.wav", imported.id());
        assertEquals("wav", imported.format());
        assertEquals(8000, imported.sampleRate());
        assertEquals(1, imported.channels());
        assertEquals(1.0, imported.durationSeconds(), 0.001);
        assertFalse(imported.downmixedToMono());
    }

    @Test
    void stereoWavImportsAsStereoWhenNotPositional() throws Exception {
        Path file = writeWav("audio/music/theme.wav", 2, 44100, 44100);
        ImportedAudio imported = AudioImporter.importFile(temp, file);
        assertEquals(2, imported.channels());
        assertFalse(imported.downmixedToMono());
        assertTrue(imported.durationSeconds() > 0.99 && imported.durationSeconds() < 1.01);
    }

    @Test
    void stereoPositionalClipIsDownmixedToMonoWithWarning() throws Exception {
        Path file = writeWav("audio/sfx/footstep.wav", 2, 44100, 44100);
        ImportedAudio imported = AudioImporter.importFile(temp, file, true);
        assertTrue(imported.downmixedToMono(),
                "A stereo positional clip must be downmixed (OpenAL positional audio needs mono)");
        assertTrue(imported.isMono());
    }

    @Test
    void zeroDurationWavIsANamedError() throws Exception {
        Path file = writeWav("audio/sfx/silent.wav", 1, 8000, 0);
        AssetImportException error = assertThrows(AssetImportException.class,
                () -> AudioImporter.importFile(temp, file));
        assertTrue(error.getMessage().contains("audio/sfx/silent.wav"));
        assertTrue(error.getMessage().contains("zero duration"));
    }

    @Test
    void unknownFormatIsANamedError() throws Exception {
        Path file = temp.resolve("audio/sfx/noise.wav");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "not audio at all");
        assertThrows(AssetImportException.class, () -> AudioImporter.importFile(temp, file));
    }

    @Test
    void validOggImportsWithDurationFromGranulePosition() throws Exception {
        Path file = writeOgg("audio/sfx/door.ogg");
        ImportedAudio imported = AudioImporter.importFile(temp, file);
        assertEquals("ogg", imported.format());
        assertEquals(44100, imported.sampleRate());
        assertEquals(2, imported.channels());
        assertEquals(1.0, imported.durationSeconds(), 0.001);
    }

    @Test
    void oggWithoutVorbisHeaderIsANamedError() throws Exception {
        Path file = temp.resolve("audio/sfx/broken.ogg");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "OggS but nothing after it");
        assertThrows(AssetImportException.class, () -> AudioImporter.importFile(temp, file));
    }

    @Test
    void wrongExtensionIsANamedError() throws Exception {
        Path file = writeWav("audio/sfx/click.mp3", 1, 8000, 8000);
        assertThrows(AssetImportException.class, () -> AudioImporter.importFile(temp, file));
    }

    /** Writes a PCM WAV: {@code frames} frames of silence at the given rate. */
    private Path writeWav(String relative, int channels, int sampleRate, int frames) throws Exception {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
        byte[] samples = new byte[frames * channels * 2];
        try (AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(samples), format, frames)) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file.toFile());
        }
        return file;
    }

    /**
     * Builds a minimal OGG Vorbis file by hand: page 1 (beginning
     * of stream) carries the 30-byte Vorbis identification header
     * (2 channels, 44100 Hz); page 2 carries a granule position
     * of 44100, i.e. exactly one second of audio.
     */
    private Path writeOgg(String relative) throws Exception {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DataOutputStream data = new DataOutputStream(out)) {
            byte[] vorbisHeader = vorbisIdHeader(2, 44100);
            writeOggPage(data, 2, 0, 0, 1, vorbisHeader);
            writeOggPage(data, 0, 44100, 1, 1, new byte[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9});
        }
        Files.write(file, out.toByteArray());
        return file;
    }

    private byte[] vorbisIdHeader(int channels, int sampleRate) {
        ByteBuffer buffer = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put((byte) 0x01);
        buffer.put("vorbis".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        buffer.putInt(0); // Vorbis version
        buffer.put((byte) channels);
        buffer.putInt(sampleRate);
        buffer.putInt(0); // bitrate maximum
        buffer.putInt(128000); // bitrate nominal
        buffer.putInt(0); // bitrate minimum
        buffer.put((byte) 0xB8); // blocksize: 2^11 / 2^8
        buffer.put((byte) 0x01); // framing flag
        return buffer.array();
    }

    private void writeOggPage(DataOutputStream out, int headerType, long granule, int sequence,
                              int serial, byte[] payload) throws Exception {
        out.write("OggS".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        out.write(0); // version
        out.write(headerType);
        ByteBuffer longs = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(granule);
        out.write(longs.array());
        ByteBuffer ints = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(serial);
        out.write(ints.array());
        ints = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(sequence);
        out.write(ints.array());
        out.writeInt(0); // CRC (not checked by the importer)
        out.write(1); // one segment
        out.write(payload.length);
        out.write(payload);
    }
}

package assets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The audio importer (Chapter 13 §13.3, Chapter 05): WAV and OGG,
 * one per type, each with validation. Rules from the plan:
 *
 * <ul>
 *   <li>An unknown format is rejected with a named error.</li>
 *   <li>A clip with a duration of 0 is rejected with a named
 *       error (a sample rate of 0 is the same failure — a header
 *       that cannot state its rate cannot state a duration).</li>
 *   <li>A stereo clip used as a 3D positional source is downmixed
 *       to mono, with a WARN — OpenAL positional audio requires
 *       mono, and a stereo positional source is silently
 *       non-positional in raw OpenAL, which this engine must not
 *       let happen silently. The downmix itself happens at decode
 *       in Phase 4; the record carries the decision now.</li>
 * </ul>
 *
 * <p>WAV is decoded through the JDK's sampled-audio support. OGG
 * is validated by parsing the Ogg container and the Vorbis
 * identification header directly — channels, sample rate and the
 * granule-position duration — with no new dependency (see ADR
 * 0005). Full OGG PCM decode and streaming arrive with the audio
 * system in Phase 4; what Issue 07 records is the validated
 * metadata. The page CRC is not checked at import: a stream whose
 * CRC fails will fail at decode in Phase 4, and import must not
 * reject a file the decoder would accept.</p>
 */
public final class AudioImporter {

    private static final Logger LOGGER = LoggerFactory.getLogger(AudioImporter.class);

    private AudioImporter() {
    }

    /**
     * Imports a WAV or OGG file. {@code positional} is true when
     * the clip will be used as a 3D positional source — only then
     * does a stereo clip trigger the downmix WARN.
     */
    public static ImportedAudio importFile(Path assetsRoot, Path file, boolean positional)
            throws AssetImportException {
        String id = AssetId.canonical(assetsRoot, file);
        String name = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        ImportedAudio imported;
        if (name.endsWith(".wav")) {
            imported = importWav(id, file);
        } else if (name.endsWith(".ogg")) {
            imported = importOgg(id, file);
        } else {
            throw new AssetImportException(id, "unsupported audio format (expected WAV or OGG)");
        }
        if (imported.durationSeconds() <= 0) {
            throw new AssetImportException(id, "audio has zero duration");
        }
        if (imported.sampleRate() <= 0) {
            throw new AssetImportException(id, "audio has a sample rate of 0");
        }
        boolean downmixed = positional && imported.channels() == 2;
        if (downmixed) {
            LOGGER.warn("Audio '{}' is stereo but used as a positional source — "
                    + "downmixing to mono (OpenAL positional audio requires mono)", id);
        }
        return new ImportedAudio(id, imported.format(), imported.sampleRate(), imported.channels(),
                imported.durationSeconds(), downmixed, imported.sha256());
    }

    /** Imports a WAV file, ignoring the positional rule (a non-positional clip). */
    public static ImportedAudio importFile(Path assetsRoot, Path file) throws AssetImportException {
        return importFile(assetsRoot, file, false);
    }

    private static ImportedAudio importWav(String id, Path file) throws AssetImportException {
        final AudioFormat format;
        final long frames;
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(file.toFile())) {
            format = stream.getFormat();
            frames = stream.getFrameLength();
        } catch (UnsupportedAudioFileException e) {
            throw new AssetImportException(id, "unknown audio format (not a readable WAV file)", e);
        } catch (IOException e) {
            throw new AssetImportException(id, "cannot read audio file: " + e.getMessage(), e);
        }
        if (frames == AudioSystem.NOT_SPECIFIED) {
            throw new AssetImportException(id, "WAV file does not state its length");
        }
        double duration = format.getFrameRate() > 0 ? frames / format.getFrameRate() : 0;
        return new ImportedAudio(id, "wav", (int) format.getSampleRate(), format.getChannels(),
                duration, false, hashOf(id, file));
    }

    /**
     * Parses an OGG Vorbis file: the OggS pages, the Vorbis
     * identification header in the first packet (channels, sample
     * rate), and the highest granule position as the duration.
     */
    private static ImportedAudio importOgg(String id, Path file) throws AssetImportException {
        final byte[] bytes;
        try {
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new AssetImportException(id, "cannot read audio file: " + e.getMessage(), e);
        }
        if (bytes.length < 27 || !isOggS(bytes, 0)) {
            throw new AssetImportException(id, "unknown audio format (not an Ogg file)");
        }
        List<Byte> payload = new ArrayList<>();
        long maxGranule = 0;
        int offset = 0;
        while (offset + 27 <= bytes.length && isOggS(bytes, offset)) {
            long granule = ByteBuffer.wrap(bytes, offset + 6, 8)
                    .order(ByteOrder.LITTLE_ENDIAN).getLong();
            if (granule > maxGranule) {
                maxGranule = granule;
            }
            int segmentCount = bytes[offset + 26] & 0xFF;
            if (offset + 27 + segmentCount > bytes.length) {
                throw new AssetImportException(id, "truncated Ogg page header");
            }
            int dataLength = 0;
            for (int i = 0; i < segmentCount; i++) {
                dataLength += bytes[offset + 27 + i] & 0xFF;
            }
            int dataStart = offset + 27 + segmentCount;
            if (dataStart + dataLength > bytes.length) {
                throw new AssetImportException(id, "truncated Ogg page data");
            }
            for (int i = 0; i < dataLength; i++) {
                payload.add(bytes[dataStart + i]);
            }
            offset = dataStart + dataLength;
        }
        if (payload.size() < 30 || payload.get(0) != 0x01
                || !isVorbis(payload, 1)) {
            throw new AssetImportException(id, "unknown audio format (not a Vorbis stream)");
        }
        byte[] header = new byte[payload.size()];
        for (int i = 0; i < header.length; i++) {
            header[i] = payload.get(i);
        }
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        int version = buffer.getInt(7);
        if (version != 0) {
            throw new AssetImportException(id, "unsupported Vorbis version " + version);
        }
        int channels = header[11] & 0xFF;
        int sampleRate = buffer.getInt(12);
        if (channels <= 0) {
            throw new AssetImportException(id, "Vorbis stream has no channels");
        }
        double duration = sampleRate > 0 ? (double) maxGranule / sampleRate : 0;
        return new ImportedAudio(id, "ogg", sampleRate, channels, duration, false, hashOf(id, file));
    }

    private static String hashOf(String id, Path file) throws AssetImportException {
        try {
            return AssetHash.sha256(file);
        } catch (IOException e) {
            throw new AssetImportException(id, "cannot read audio file to hash it: " + e.getMessage(), e);
        }
    }

    private static boolean isOggS(byte[] bytes, int offset) {
        return bytes[offset] == 'O' && bytes[offset + 1] == 'g'
                && bytes[offset + 2] == 'g' && bytes[offset + 3] == 'S';
    }

    private static boolean isVorbis(List<Byte> payload, int offset) {
        return payload.size() >= offset + 6
                && payload.get(offset) == 'v' && payload.get(offset + 1) == 'o'
                && payload.get(offset + 2) == 'r' && payload.get(offset + 3) == 'b'
                && payload.get(offset + 4) == 'i' && payload.get(offset + 5) == 's';
    }
}

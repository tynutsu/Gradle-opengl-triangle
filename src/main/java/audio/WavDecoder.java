package audio;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * WAV decoding (Chapter 05 §5.7): PCM 8/16-bit, mono/stereo,
 * any sample rate — resampled to the device rate on load.
 * A corrupt or non-PCM WAV is a named failure, never a crash:
 * the game continues without that clip (silence + WARN).
 */
public final class WavDecoder {

    private WavDecoder() {
    }

    /** The decoded form of a WAV file, before resampling. */
    public record DecodedWav(int sampleRate, int channels, short[] pcm) {
        public float durationSeconds() {
            return sampleRate == 0 ? 0f : (float) (pcm.length / Math.max(1, channels)) / sampleRate;
        }
    }

    /** Decodes a WAV file to 16-bit interleaved PCM. */
    public static DecodedWav decode(Path file) throws AudioLoadException {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new AudioLoadException(file.toString(), "cannot read WAV file: " + e.getMessage(), e);
        }
        return decodeBytes(bytes, file.toString());
    }

    /** Decodes WAV bytes to 16-bit interleaved PCM. */
    public static DecodedWav decodeBytes(byte[] bytes, String assetId) throws AudioLoadException {
        if (bytes.length < 44 || bytes[0] != 'R' || bytes[1] != 'I' || bytes[2] != 'F' || bytes[3] != 'F') {
            throw new AudioLoadException(assetId, "unknown audio format (not a RIFF/WAV file)");
        }
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int channels = 0;
        int sampleRate = 0;
        int bitsPerSample = 0;
        int format = 0;
        byte[] data = null;
        int offset = 12;
        while (offset + 8 <= bytes.length) {
            String chunkId = new String(bytes, offset, 4, java.nio.charset.StandardCharsets.US_ASCII);
            int chunkSize = buffer.getInt(offset + 4);
            if (chunkSize < 0 || offset + 8 + chunkSize > bytes.length) {
                throw new AudioLoadException(assetId, "truncated WAV chunk '" + chunkId + "'");
            }
            if (chunkId.equals("fmt ")) {
                if (chunkSize < 16) {
                    throw new AudioLoadException(assetId, "WAV fmt chunk too short");
                }
                format = buffer.getShort(offset + 8) & 0xFFFF;
                channels = buffer.getShort(offset + 10) & 0xFFFF;
                sampleRate = buffer.getInt(offset + 12);
                bitsPerSample = buffer.getShort(offset + 22) & 0xFFFF;
            } else if (chunkId.equals("data")) {
                data = new byte[chunkSize];
                System.arraycopy(bytes, offset + 8, data, 0, chunkSize);
            }
            offset += 8 + chunkSize + (chunkSize % 2);
        }
        if (format != 1) {
            throw new AudioLoadException(assetId,
                    "unsupported WAV format " + format + " (only PCM is supported)");
        }
        if (channels != 1 && channels != 2) {
            throw new AudioLoadException(assetId, "unsupported WAV channel count " + channels);
        }
        if (sampleRate <= 0) {
            throw new AudioLoadException(assetId, "WAV file has a sample rate of 0");
        }
        if (bitsPerSample != 8 && bitsPerSample != 16) {
            throw new AudioLoadException(assetId, "unsupported WAV bit depth " + bitsPerSample);
        }
        if (data == null || data.length == 0) {
            throw new AudioLoadException(assetId, "audio has zero duration");
        }
        short[] pcm = new short[data.length / (bitsPerSample / 8)];
        if (bitsPerSample == 16) {
            ByteBuffer dataBuffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < pcm.length; i++) {
                pcm[i] = dataBuffer.getShort();
            }
        } else {
            for (int i = 0; i < pcm.length; i++) {
                pcm[i] = (short) (((data[i] & 0xFF) - 128) << 8);
            }
        }
        return new DecodedWav(sampleRate, channels, pcm);
    }
}

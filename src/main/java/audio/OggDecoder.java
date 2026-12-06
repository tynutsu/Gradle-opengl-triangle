package audio;

import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * OGG Vorbis decoding through LWJGL's STB Vorbis bindings
 * (Chapter 05 §5.7 — no new dependency). Two uses:
 *
 * <ul>
 *   <li>Full decode, for short SFX: {@link #decode(Path)}.</li>
 *   <li>Chunked decode, for streamed music:
 *       {@link OggStream}, opened once and read a chunk at a
 *       time by {@link MusicStreamer}.</li>
 * </ul>
 *
 * <p>A corrupt OGG is a named failure ({@link AudioLoadException}),
 * never a crash. A stream whose page CRC fails will fail here, at
 * decode — import deliberately does not check CRCs (see ADR 0005).</p>
 */
public final class OggDecoder {

    private static final Logger LOGGER = LoggerFactory.getLogger(OggDecoder.class);

    private OggDecoder() {
    }

    /** A fully decoded OGG file. */
    public record DecodedOgg(int sampleRate, int channels, short[] pcm) {
        public float durationSeconds() {
            return sampleRate == 0 ? 0f : (float) (pcm.length / Math.max(1, channels)) / sampleRate;
        }
    }

    /** Decodes a whole OGG file to 16-bit interleaved PCM. */
    public static DecodedOgg decode(Path file) throws AudioLoadException {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new AudioLoadException(file.toString(), "cannot read OGG file: " + e.getMessage(), e);
        }
        try (OggStream stream = openBytes(bytes, file.toString())) {
            return stream.decodeAll();
        }
    }

    /** Opens an OGG file for chunked (streaming) reads. The caller must close it. */
    public static OggStream open(Path file) throws AudioLoadException {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new AudioLoadException(file.toString(), "cannot read OGG file: " + e.getMessage(), e);
        }
        return openBytes(bytes, file.toString());
    }

    private static OggStream openBytes(byte[] bytes, String assetId) throws AudioLoadException {
        ByteBuffer data = MemoryUtil.memAlloc(bytes.length);
        data.put(bytes).flip();
        IntBuffer error = MemoryUtil.memAllocInt(1);
        long handle;
        try {
            handle = STBVorbis.stb_vorbis_open_memory(data, error, null);
        } catch (RuntimeException e) {
            MemoryUtil.memFree(data);
            MemoryUtil.memFree(error);
            throw new AudioLoadException(assetId, "unknown audio format (not a Vorbis stream)", e);
        }
        int errorCode = error.get(0);
        MemoryUtil.memFree(error);
        if (handle == MemoryUtil.NULL || errorCode != 0) {
            MemoryUtil.memFree(data);
            if (handle != MemoryUtil.NULL) {
                STBVorbis.stb_vorbis_close(handle);
            }
            throw new AudioLoadException(assetId,
                    "unknown audio format (not a Vorbis stream, error " + errorCode + ")");
        }
        return new OggStream(handle, data, assetId);
    }

    /** A chunked OGG reader: one open stream, read a chunk at a time, seekable for loops. */
    public static final class OggStream implements AutoCloseable {

        private final long handle;
        private final ByteBuffer data;
        private final String assetId;
        private final int channels;
        private final int sampleRate;
        private boolean closed;

        private OggStream(long handle, ByteBuffer data, String assetId) {
            this.handle = handle;
            this.data = data;
            this.assetId = assetId;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                STBVorbisInfo info = STBVorbisInfo.malloc(stack);
                STBVorbis.stb_vorbis_get_info(handle, info);
                this.channels = info.channels();
                this.sampleRate = info.sample_rate();
            }
            LOGGER.debug("Opened OGG '{}': {} channels, {} Hz", assetId, channels, sampleRate);
        }

        public int channels() {
            return channels;
        }

        public int sampleRate() {
            return sampleRate;
        }

        /** The total length in frames (samples per channel). */
        public int totalFrames() {
            return STBVorbis.stb_vorbis_stream_length_in_samples(handle);
        }

        /** The current playhead in frames. */
        public int positionFrames() {
            return STBVorbis.stb_vorbis_get_sample_offset(handle);
        }

        /** Seeks the playhead to a frame (sample-accurate — a loop that clicks is a bug, §5.6). */
        public void seekFrames(int frame) {
            STBVorbis.stb_vorbis_seek(handle, frame);
        }

        /**
         * Reads up to {@code frames} frames of interleaved PCM.
         * Returns the frames actually read (0 at end of stream).
         */
        public short[] readFrames(int frames) {
            ShortBuffer out = MemoryUtil.memAllocShort(frames * channels);
            try {
                int read = STBVorbis.stb_vorbis_get_samples_short_interleaved(handle, channels, out);
                short[] pcm = new short[read * channels];
                out.get(pcm);
                return pcm;
            } finally {
                MemoryUtil.memFree(out);
            }
        }

        /** Decodes the whole stream (short clips only — music streams instead). */
        public DecodedOgg decodeAll() {
            int total = totalFrames();
            ShortBuffer out = MemoryUtil.memAllocShort(Math.max(0, total) * channels);
            try {
                int read = STBVorbis.stb_vorbis_get_samples_short_interleaved(handle, channels, out);
                short[] pcm = new short[read * channels];
                out.get(pcm);
                return new DecodedOgg(sampleRate, channels, pcm);
            } finally {
                MemoryUtil.memFree(out);
            }
        }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                STBVorbis.stb_vorbis_close(handle);
                MemoryUtil.memFree(data);
            }
        }
    }
}

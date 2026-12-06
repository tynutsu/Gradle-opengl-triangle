package audio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Music streaming (Chapter 05 §5.6): OGG Vorbis, decoded in
 * chunks, double-buffered — a 3-minute stereo track at 44.1 kHz
 * is ~30 MB decoded and must never sit fully in memory. The
 * streamer owns one backend source; each tick it unqueues
 * played buffers (deleting them — OpenAL buffers are immutable,
 * so every chunk gets a fresh buffer) and refills from the
 * stream. Decoding happens on the audio thread, never the main
 * thread.
 *
 * <p>Looping is sample-accurate: a music clip has loop points
 * ({@code loopStartSeconds}, {@code loopEndSeconds}, default 0 /
 * end) so an intro can play once and the body loops seamlessly —
 * the streamer seeks to {@code loopStart} when the playhead
 * passes {@code loopEnd}, truncating the chunk at the boundary
 * so the waveform is continuous across the loop.</p>
 */
public final class MusicStreamer {

    private static final Logger LOGGER = LoggerFactory.getLogger(MusicStreamer.class);

    /** Frames decoded per chunk (~93 ms at 44.1 kHz). */
    public static final int CHUNK_FRAMES = 4096;

    /** Buffers kept queued ahead of the playhead (double-buffered). */
    public static final int QUEUE_DEPTH = 2;

    private final AudioBackend backend;
    private final OggDecoder.OggStream stream;
    private final String assetId;
    private final int channels;
    private final int sampleRate;
    private final int loopStartFrames;
    private final int loopEndFrames;
    private final boolean loop;
    private final int sourceHandle;
    private boolean started;
    private boolean finished;

    /**
     * Streams {@code file} through an existing backend source.
     * The source belongs to the voice (created by
     * {@link AudioManager} before the streamer, so the
     * manager's gains, fades and ducking land on the source
     * that is actually playing — a streamer that created its
     * own source would play at full volume past the mixer).
     */
    public MusicStreamer(AudioBackend backend, Path file, String assetId,
                         float loopStartSeconds, float loopEndSeconds, boolean loop,
                         int sourceHandle)
            throws AudioLoadException {
        this.backend = backend;
        this.assetId = assetId;
        this.loop = loop;
        this.stream = OggDecoder.open(file);
        this.channels = stream.channels();
        this.sampleRate = stream.sampleRate();
        this.loopStartFrames = Math.max(0, (int) (loopStartSeconds * sampleRate));
        int totalFrames = stream.totalFrames();
        int loopEnd = loopEndSeconds > 0 ? (int) (loopEndSeconds * sampleRate) : totalFrames;
        this.loopEndFrames = Math.min(totalFrames, Math.max(loopStartFrames, loopEnd));
        this.sourceHandle = sourceHandle;
        LOGGER.debug("Streaming '{}': {} channels, {} Hz, {} frames, loop {}-{}",
                assetId, channels, sampleRate, totalFrames, loopStartFrames, loopEndFrames);
    }

    /** The backend source handle. */
    public int sourceHandle() {
        return sourceHandle;
    }

    /** The clip asset id. */
    public String assetId() {
        return assetId;
    }

    /** True once the stream has ended (non-looping) and every buffer has played. */
    public boolean finished() {
        return finished;
    }

    /** Fills the queue and starts playback. */
    public void start() {
        if (started) {
            return;
        }
        started = true;
        for (int i = 0; i < QUEUE_DEPTH; i++) {
            if (!refill()) {
                break;
            }
        }
        if (backend.buffersQueued(sourceHandle) > 0) {
            backend.playSource(sourceHandle);
        } else {
            finished = true;
        }
    }

    /** One tick: recycle played buffers, refill the queue, stop at end of stream. */
    public void update() {
        if (!started || finished) {
            return;
        }
        for (int buffer : backend.unqueueBuffers(sourceHandle)) {
            backend.deleteBuffer(buffer);
        }
        while (backend.buffersQueued(sourceHandle) < QUEUE_DEPTH) {
            if (!refill()) {
                break;
            }
        }
        if (!backend.isPlaying(sourceHandle) && backend.buffersQueued(sourceHandle) > 0) {
            backend.playSource(sourceHandle);
        }
        if (backend.buffersQueued(sourceHandle) == 0
                && stream.positionFrames() >= loopEndFrames && !loop) {
            finished = true;
        }
    }

    /**
     * Stops playback and releases the queued buffers and the
     * stream. The source itself belongs to the voice and is
     * deleted by the manager — deleting it here too would
     * delete the voice's source twice.
     */
    public void close() {
        backend.stopSource(sourceHandle);
        for (int buffer : backend.unqueueBuffers(sourceHandle)) {
            backend.deleteBuffer(buffer);
        }
        stream.close();
    }

    /**
     * Decodes one chunk and queues it. Returns false when the
     * stream is exhausted (non-looping end) — nothing is queued.
     */
    private boolean refill() {
        int position = stream.positionFrames();
        if (position >= loopEndFrames) {
            if (loop) {
                stream.seekFrames(loopStartFrames);
                position = loopStartFrames;
            } else {
                return false;
            }
        }
        int wanted = Math.min(CHUNK_FRAMES, loopEndFrames - position);
        if (wanted <= 0) {
            return false;
        }
        short[] pcm = stream.readFrames(wanted);
        if (pcm.length == 0) {
            return false;
        }
        int buffer = backend.createBuffer(pcm, channels, sampleRate);
        backend.queueBuffers(sourceHandle, new int[]{buffer});
        return true;
    }
}

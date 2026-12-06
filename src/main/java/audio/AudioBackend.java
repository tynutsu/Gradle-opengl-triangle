package audio;

/**
 * The audio backend (Chapter 05 §5.3): everything that touches
 * OpenAL, behind one interface, so the rest of the engine never
 * calls OpenAL directly and the tests never need a sound card.
 * All calls on a backend happen on the one dedicated audio
 * thread ({@link AudioManager} owns it) — the backend makes no
 * threading promises of its own.
 *
 * <p>Two implementations: {@link OpenAlAudioBackend} (real
 * OpenAL via LWJGL) and {@link NullAudioBackend} (records
 * calls, plays nothing — the null-device fallback, and the
 * backend the tests use).</p>
 */
public interface AudioBackend {

    /** Opens the device and context. Returns the device sample rate, or 0 when no device exists. */
    int open(String deviceName);

    /** True when a real device is open. */
    boolean isOpen();

    /** The device sample rate, or 0 when no device is open. */
    int deviceSampleRate();

    /** True when the driver supports EFX reverb. */
    boolean efxSupported();

    /** Creates a buffer from 16-bit interleaved PCM. Returns a backend buffer handle. */
    int createBuffer(short[] pcm, int channels, int sampleRate);

    /** Deletes a buffer. */
    void deleteBuffer(int bufferHandle);

    /** Creates a source. Returns a backend source handle. */
    int createSource();

    /** Deletes a source. */
    void deleteSource(int sourceHandle);

    /** Sets the (single) buffer on a source. */
    void setSourceBuffer(int sourceHandle, int bufferHandle);

    /** Queues buffers on a source (streaming). */
    void queueBuffers(int sourceHandle, int[] bufferHandles);

    /** Unqueues the processed buffers on a source, returning their handles. */
    int[] unqueueBuffers(int sourceHandle);

    /** The number of buffers queued on a source. */
    int buffersQueued(int sourceHandle);

    /** The number of buffers already played on a source. */
    int buffersProcessed(int sourceHandle);

    /** Starts a source playing. */
    void playSource(int sourceHandle);

    /** Stops a source. */
    void stopSource(int sourceHandle);

    /** Pauses a source. */
    void pauseSource(int sourceHandle);

    /** True when the source is currently playing. */
    boolean isPlaying(int sourceHandle);

    /** Sets the source gain (0.0–1.0, already bus- and distance-adjusted by the caller). */
    void setSourceGain(int sourceHandle, float gain);

    /** Sets the source pitch. */
    void setSourcePitch(int sourceHandle, float pitch);

    /** Sets whether the source loops. */
    void setSourceLooping(int sourceHandle, boolean looping);

    /** Sets whether the source is relative to the listener (non-spatial). */
    void setSourceRelative(int sourceHandle, boolean relative);

    /** Sets the source position (ignored for relative sources). */
    void setSourcePosition(int sourceHandle, float x, float y, float z);

    /** Sets the source velocity (for Doppler). */
    void setSourceVelocity(int sourceHandle, float x, float y, float z);

    /** Sets the distance-model parameters for a spatial source. */
    void setSourceDistances(int sourceHandle, float minDistance, float maxDistance, float rolloff);

    /** Sets the listener position, facing and velocity. */
    void setListener(float x, float y, float z, float forwardX, float forwardY, float forwardZ,
                     float upX, float upY, float upZ, float velX, float velY, float velZ);

    /** Sets the Doppler factor (1.0 realistic, 0.0 disabled). */
    void setDopplerFactor(float factor);

    /** Applies a reverb preset to all sources (a no-op when EFX is unavailable). */
    void applyReverb(ReverbPreset preset);

    /** Releases every source and buffer, destroys the context and closes the device. */
    void close();
}

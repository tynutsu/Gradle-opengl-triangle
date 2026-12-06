package audio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

/**
 * The null backend: records every call, plays nothing. It is
 * the null-device fallback (Chapter 05 §5.10 — the game plays
 * silently, WARN, no crash) and the backend the tests use, so
 * the suite never needs a sound card. Its recorded state is
 * inspectable, so tests assert on what the manager asked for
 * rather than on what a speaker did.
 */
public final class NullAudioBackend implements AudioBackend {

    /** The observable state of one source. */
    public static final class SourceState {
        public int buffer = -1;
        public final Queue<Integer> queued = new ArrayDeque<>();
        public boolean playing;
        public boolean looping;
        public boolean relative;
        public float gain = 1f;
        public float pitch = 1f;
        public float x, y, z;
        public float minDistance = 1f;
        public float maxDistance = 30f;
        public float rolloff = 1f;
    }

    private final Map<Integer, SourceState> sources = new LinkedHashMap<>();
    private final Map<Integer, short[]> buffers = new HashMap<>();
    private final List<String> calls = new ArrayList<>();
    private int nextHandle = 1;
    private boolean open;
    private float[] listener = new float[12];
    private float dopplerFactor = 1f;
    private ReverbPreset reverb = ReverbPreset.NONE;
    private boolean closed;

    @Override
    public int open(String deviceName) {
        calls.add("open(" + deviceName + ")");
        open = true;
        return 44100;
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public int deviceSampleRate() {
        return open ? 44100 : 0;
    }

    @Override
    public boolean efxSupported() {
        return false;
    }

    @Override
    public int createBuffer(short[] pcm, int channels, int sampleRate) {
        int handle = nextHandle++;
        buffers.put(handle, pcm);
        calls.add("createBuffer(" + handle + ")");
        return handle;
    }

    @Override
    public void deleteBuffer(int bufferHandle) {
        buffers.remove(bufferHandle);
        calls.add("deleteBuffer(" + bufferHandle + ")");
    }

    @Override
    public int createSource() {
        int handle = nextHandle++;
        sources.put(handle, new SourceState());
        calls.add("createSource(" + handle + ")");
        return handle;
    }

    @Override
    public void deleteSource(int sourceHandle) {
        sources.remove(sourceHandle);
        calls.add("deleteSource(" + sourceHandle + ")");
    }

    @Override
    public void setSourceBuffer(int sourceHandle, int bufferHandle) {
        SourceState state = requireSource(sourceHandle);
        state.buffer = bufferHandle;
        calls.add("setSourceBuffer(" + sourceHandle + "," + bufferHandle + ")");
    }

    @Override
    public void queueBuffers(int sourceHandle, int[] bufferHandles) {
        SourceState state = requireSource(sourceHandle);
        for (int buffer : bufferHandles) {
            state.queued.add(buffer);
        }
        calls.add("queueBuffers(" + sourceHandle + "," + bufferHandles.length + ")");
    }

    @Override
    public int[] unqueueBuffers(int sourceHandle) {
        SourceState state = requireSource(sourceHandle);
        int[] result = state.queued.stream().mapToInt(Integer::intValue).toArray();
        state.queued.clear();
        return result;
    }

    @Override
    public int buffersQueued(int sourceHandle) {
        return requireSource(sourceHandle).queued.size();
    }

    @Override
    public int buffersProcessed(int sourceHandle) {
        // The null backend never advances playback; nothing is ever processed.
        return 0;
    }

    @Override
    public void playSource(int sourceHandle) {
        requireSource(sourceHandle).playing = true;
        calls.add("playSource(" + sourceHandle + ")");
    }

    @Override
    public void stopSource(int sourceHandle) {
        requireSource(sourceHandle).playing = false;
        calls.add("stopSource(" + sourceHandle + ")");
    }

    @Override
    public void pauseSource(int sourceHandle) {
        requireSource(sourceHandle).playing = false;
        calls.add("pauseSource(" + sourceHandle + ")");
    }

    @Override
    public boolean isPlaying(int sourceHandle) {
        SourceState state = sources.get(sourceHandle);
        return state != null && state.playing;
    }

    @Override
    public void setSourceGain(int sourceHandle, float gain) {
        requireSource(sourceHandle).gain = gain;
    }

    @Override
    public void setSourcePitch(int sourceHandle, float pitch) {
        requireSource(sourceHandle).pitch = pitch;
    }

    @Override
    public void setSourceLooping(int sourceHandle, boolean looping) {
        requireSource(sourceHandle).looping = looping;
    }

    @Override
    public void setSourceRelative(int sourceHandle, boolean relative) {
        requireSource(sourceHandle).relative = relative;
    }

    @Override
    public void setSourcePosition(int sourceHandle, float x, float y, float z) {
        SourceState state = requireSource(sourceHandle);
        state.x = x;
        state.y = y;
        state.z = z;
    }

    @Override
    public void setSourceVelocity(int sourceHandle, float x, float y, float z) {
        calls.add("setSourceVelocity(" + sourceHandle + ")");
    }

    @Override
    public void setSourceDistances(int sourceHandle, float minDistance, float maxDistance, float rolloff) {
        SourceState state = requireSource(sourceHandle);
        state.minDistance = minDistance;
        state.maxDistance = maxDistance;
        state.rolloff = rolloff;
    }

    @Override
    public void setListener(float x, float y, float z, float forwardX, float forwardY, float forwardZ,
                            float upX, float upY, float upZ, float velX, float velY, float velZ) {
        listener = new float[]{x, y, z, forwardX, forwardY, forwardZ, upX, upY, upZ, velX, velY, velZ};
        calls.add("setListener");
    }

    @Override
    public void setDopplerFactor(float factor) {
        dopplerFactor = factor;
    }

    @Override
    public void applyReverb(ReverbPreset preset) {
        reverb = preset;
        calls.add("applyReverb(" + preset + ")");
    }

    @Override
    public void close() {
        closed = true;
        open = false;
        sources.clear();
        buffers.clear();
        calls.add("close");
    }

    /** The recorded state of a source, or null when it was deleted. */
    public SourceState sourceState(int sourceHandle) {
        return sources.get(sourceHandle);
    }

    /** All live source handles. */
    public List<Integer> sourceHandles() {
        return new ArrayList<>(sources.keySet());
    }

    /** The last listener values set (x, y, z, forward, up, velocity — 12 floats). */
    public float[] listener() {
        return listener.clone();
    }

    /** The Doppler factor last set. */
    public float dopplerFactor() {
        return dopplerFactor;
    }

    /** The reverb preset last applied. */
    public ReverbPreset reverb() {
        return reverb;
    }

    /** The recorded call log (for tests that assert on the sequence, not just the state). */
    public List<String> calls() {
        return List.copyOf(calls);
    }

    /** True once {@link #close} has run. */
    public boolean closed() {
        return closed;
    }

    private SourceState requireSource(int sourceHandle) {
        SourceState state = sources.get(sourceHandle);
        if (state == null) {
            throw new IllegalStateException("Unknown audio source handle " + sourceHandle);
        }
        return state;
    }
}

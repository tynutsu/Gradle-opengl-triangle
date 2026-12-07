package audio;

import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.EXTEfx;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * The real backend: OpenAL via LWJGL (Chapter 05 §5.2). All
 * calls on this backend happen on the one dedicated audio
 * thread — the AL context is created and made current there,
 * and the capabilities are created there too. The game never
 * calls OpenAL directly; everything goes through
 * {@link AudioManager} and this class.
 *
 * <p>EFX reverb uses one auxiliary effect slot shared by every
 * source. When the driver lacks EFX, reverb is a no-op (the
 * manager logs the WARN once at startup).</p>
 */
public final class OpenAlAudioBackend implements AudioBackend {

    private static final Logger LOGGER = LoggerFactory.getLogger(OpenAlAudioBackend.class);

    private long device = MemoryUtil.NULL;
    private long context = MemoryUtil.NULL;
    private int sampleRate;
    private boolean efxSupported;
    private int effectSlot = -1;
    private int effect = -1;

    @Override
    public int open(String deviceName) {
        device = ALC10.alcOpenDevice(deviceName);
        if (device == MemoryUtil.NULL) {
            LOGGER.warn("OpenAL: could not open audio device '{}'", deviceName);
            return 0;
        }
        context = ALC10.alcCreateContext(device, (IntBuffer) null);
        if (context == MemoryUtil.NULL) {
            LOGGER.warn("OpenAL: could not create an audio context");
            ALC10.alcCloseDevice(device);
            device = MemoryUtil.NULL;
            return 0;
        }
        ALC10.alcMakeContextCurrent(context);
        ALCCapabilities alcCaps = ALC.createCapabilities(device);
        AL.createCapabilities(alcCaps);
        sampleRate = ALC10.alcGetInteger(device, ALC10.ALC_FREQUENCY);
        if (sampleRate <= 0) {
            sampleRate = 44100;
        }
        AL10.alDistanceModel(AL10.AL_INVERSE_DISTANCE_CLAMPED);
        efxSupported = alcCaps.ALC_EXT_EFX;
        LOGGER.info("OpenAL: device opened at {} Hz, EFX {}", sampleRate,
                efxSupported ? "supported" : "not supported");
        if (checkError("open")) {
            close();
            return 0;
        }
        return sampleRate;
    }

    @Override
    public boolean isOpen() {
        return device != MemoryUtil.NULL;
    }

    @Override
    public int deviceSampleRate() {
        return sampleRate;
    }

    @Override
    public boolean efxSupported() {
        return efxSupported;
    }

    @Override
    public int createBuffer(short[] pcm, int channels, int sampleRate) {
        int buffer = AL10.alGenBuffers();
        int format = channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16;
        AL10.alBufferData(buffer, format, pcm, sampleRate);
        checkError("createBuffer");
        return buffer;
    }

    @Override
    public void deleteBuffer(int bufferHandle) {
        AL10.alDeleteBuffers(bufferHandle);
    }

    @Override
    public int createSource() {
        int source = AL10.alGenSources();
        checkError("createSource");
        return source;
    }

    @Override
    public void deleteSource(int sourceHandle) {
        AL10.alDeleteSources(sourceHandle);
    }

    @Override
    public void setSourceBuffer(int sourceHandle, int bufferHandle) {
        AL10.alSourcei(sourceHandle, AL10.AL_BUFFER, bufferHandle);
    }

    @Override
    public void queueBuffers(int sourceHandle, int[] bufferHandles) {
        AL10.alSourceQueueBuffers(sourceHandle, bufferHandles);
        checkError("queueBuffers");
    }

    @Override
    public int[] unqueueBuffers(int sourceHandle) {
        int processed = buffersProcessed(sourceHandle);
        if (processed <= 0) {
            return new int[0];
        }
        int[] buffers = new int[processed];
        AL10.alSourceUnqueueBuffers(sourceHandle, buffers);
        return buffers;
    }

    @Override
    public int buffersQueued(int sourceHandle) {
        return AL10.alGetSourcei(sourceHandle, AL10.AL_BUFFERS_QUEUED);
    }

    @Override
    public int buffersProcessed(int sourceHandle) {
        return AL10.alGetSourcei(sourceHandle, AL10.AL_BUFFERS_PROCESSED);
    }

    @Override
    public void playSource(int sourceHandle) {
        AL10.alSourcePlay(sourceHandle);
    }

    @Override
    public void stopSource(int sourceHandle) {
        AL10.alSourceStop(sourceHandle);
    }

    @Override
    public void pauseSource(int sourceHandle) {
        AL10.alSourcePause(sourceHandle);
    }

    @Override
    public boolean isPlaying(int sourceHandle) {
        return AL10.alGetSourcei(sourceHandle, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING;
    }

    @Override
    public void setSourceGain(int sourceHandle, float gain) {
        AL10.alSourcef(sourceHandle, AL10.AL_GAIN, gain);
    }

    @Override
    public void setSourcePitch(int sourceHandle, float pitch) {
        AL10.alSourcef(sourceHandle, AL10.AL_PITCH, pitch);
    }

    @Override
    public void setSourceLooping(int sourceHandle, boolean looping) {
        AL10.alSourcei(sourceHandle, AL10.AL_LOOPING, looping ? AL10.AL_TRUE : AL10.AL_FALSE);
    }

    @Override
    public void setSourceRelative(int sourceHandle, boolean relative) {
        AL10.alSourcei(sourceHandle, AL10.AL_SOURCE_RELATIVE, relative ? AL10.AL_TRUE : AL10.AL_FALSE);
    }

    @Override
    public void setSourcePosition(int sourceHandle, float x, float y, float z) {
        AL10.alSource3f(sourceHandle, AL10.AL_POSITION, x, y, z);
    }

    @Override
    public void setSourceVelocity(int sourceHandle, float x, float y, float z) {
        AL10.alSource3f(sourceHandle, AL10.AL_VELOCITY, x, y, z);
    }

    @Override
    public void setSourceDistances(int sourceHandle, float minDistance, float maxDistance, float rolloff) {
        AL10.alSourcef(sourceHandle, AL10.AL_REFERENCE_DISTANCE, minDistance);
        AL10.alSourcef(sourceHandle, AL10.AL_MAX_DISTANCE, maxDistance);
        AL10.alSourcef(sourceHandle, AL10.AL_ROLLOFF_FACTOR, rolloff);
    }

    @Override
    public void setListener(float x, float y, float z, float forwardX, float forwardY, float forwardZ,
                            float upX, float upY, float upZ, float velX, float velY, float velZ) {
        AL10.alListener3f(AL10.AL_POSITION, x, y, z);
        try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
            FloatBuffer orientation = stack.mallocFloat(6);
            orientation.put(forwardX).put(forwardY).put(forwardZ).put(upX).put(upY).put(upZ).flip();
            AL10.alListenerfv(AL10.AL_ORIENTATION, orientation);
        }
        AL10.alListener3f(AL10.AL_VELOCITY, velX, velY, velZ);
    }

    @Override
    public void setDopplerFactor(float factor) {
        AL10.alDopplerFactor(factor);
    }

    @Override
    public void applyReverb(ReverbPreset preset) {
        if (!efxSupported) {
            return;
        }
        if (preset == ReverbPreset.NONE) {
            if (effectSlot != -1) {
                EXTEfx.alAuxiliaryEffectSloti(effectSlot, EXTEfx.AL_EFFECTSLOT_EFFECT, EXTEfx.AL_EFFECT_NULL);
            }
            return;
        }
        ensureReverbEffect();
        if (effect == -1 || effectSlot == -1) {
            return;
        }
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, preset.decaySeconds());
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DENSITY, preset.density());
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DIFFUSION, preset.diffusion());
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, preset.gain());
        EXTEfx.alAuxiliaryEffectSloti(effectSlot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
        checkError("applyReverb");
    }

    /**
     * Routes a source through the reverb slot (call after the
     * preset is applied). Sources on the MUSIC bus skip reverb —
     * music is mixed dry, the way the soundscape table mixes it.
     */
    public void sendToReverb(int sourceHandle, boolean send) {
        if (!efxSupported || effectSlot == -1) {
            return;
        }
        AL11.alSource3i(sourceHandle, EXTEfx.AL_AUXILIARY_SEND_FILTER,
                send ? effectSlot : EXTEfx.AL_EFFECTSLOT_NULL, 0, EXTEfx.AL_FILTER_NULL);
    }

    @Override
    public void close() {
        if (effect != -1) {
            EXTEfx.alDeleteEffects(effect);
            effect = -1;
        }
        if (effectSlot != -1) {
            EXTEfx.alDeleteAuxiliaryEffectSlots(effectSlot);
            effectSlot = -1;
        }
        if (context != MemoryUtil.NULL) {
            ALC10.alcMakeContextCurrent(MemoryUtil.NULL);
            ALC10.alcDestroyContext(context);
            context = MemoryUtil.NULL;
        }
        if (device != MemoryUtil.NULL) {
            ALC10.alcCloseDevice(device);
            device = MemoryUtil.NULL;
        }
        sampleRate = 0;
        efxSupported = false;
    }

    private void ensureReverbEffect() {
        if (effect == -1) {
            effect = EXTEfx.alGenEffects();
            EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
        }
        if (effectSlot == -1) {
            effectSlot = EXTEfx.alGenAuxiliaryEffectSlots();
        }
    }

    /** Logs an OpenAL error at WARN; true when an error was found. */
    private boolean checkError(String what) {
        int error = AL10.alGetError();
        if (error != AL10.AL_NO_ERROR) {
            LOGGER.warn("OpenAL error after {}: 0x{}", what, Integer.toHexString(error));
            return true;
        }
        return false;
    }
}

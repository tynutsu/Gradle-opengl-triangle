package audio;

import assets.AssetImportException;
import assets.AudioImporter;
import assets.ImportedAudio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Loads a playable clip from an asset file (Chapter 05 §5.7).
 * The importer ({@link AudioImporter}) validates first — an
 * unknown format, a zero duration or a zero sample rate is
 * rejected there with a named error — and this loader decodes.
 *
 * <ul>
 *   <li>WAV and OGG are both decoded to 16-bit PCM.</li>
 *   <li>Every clip is resampled to the device rate on load
 *       (logged at DEBUG).</li>
 *   <li>A stereo clip used as a 3D positional source is
 *       downmixed to mono with a WARN — OpenAL positional audio
 *       requires mono, and a stereo positional source is silently
 *       non-positional in raw OpenAL.</li>
 *   <li>Short clips (≤ 5 s, or ≤ 1 MB decoded) are fully loaded;
 *       longer OGG music is streamed by {@link MusicStreamer}
 *       instead — see {@link #loadStreamed}.</li>
 * </ul>
 */
public final class AudioClipLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger(AudioClipLoader.class);

    /** Fully load when the clip is at most this long (short SFX, §5.6). */
    public static final float STREAM_ABOVE_SECONDS = 5f;
    /** Fully load when the decoded data is at most this big (§5.6). */
    public static final int STREAM_ABOVE_BYTES = 1024 * 1024;

    private final Path assetsRoot;
    private int deviceSampleRate;

    public AudioClipLoader(Path assetsRoot, int deviceSampleRate) {
        if (assetsRoot == null) {
            throw new IllegalArgumentException("An assets root is required");
        }
        if (deviceSampleRate <= 0) {
            throw new IllegalArgumentException("The device sample rate must be above 0");
        }
        this.assetsRoot = assetsRoot;
        this.deviceSampleRate = deviceSampleRate;
    }

    /** Updates the rate clips are resampled to (known only once the device is open). */
    public void setDeviceSampleRate(int deviceSampleRate) {
        if (deviceSampleRate > 0) {
            this.deviceSampleRate = deviceSampleRate;
        }
    }

    /** Loads a clip fully into memory (short SFX). Use {@link #loadStreamed} for music. */
    public AudioClip load(String assetId, Path file, boolean positional) throws AudioLoadException {
        ImportedAudio imported = importValidated(assetId, file, positional);
        short[] pcm;
        int channels = imported.channels();
        int sampleRate = imported.sampleRate();
        if (imported.format().equals("wav")) {
            WavDecoder.DecodedWav decoded = WavDecoder.decode(file);
            pcm = decoded.pcm();
            channels = decoded.channels();
            sampleRate = decoded.sampleRate();
        } else {
            OggDecoder.DecodedOgg decoded = OggDecoder.decode(file);
            pcm = decoded.pcm();
            channels = decoded.channels();
            sampleRate = decoded.sampleRate();
        }
        if (sampleRate != deviceSampleRate) {
            LOGGER.debug("Resampling '{}' from {} Hz to {} Hz", assetId, sampleRate, deviceSampleRate);
            pcm = PcmResampler.resample(pcm, channels, sampleRate, deviceSampleRate);
            sampleRate = deviceSampleRate;
        }
        if (positional && channels == 2) {
            LOGGER.warn("Audio '{}' is stereo but used as a positional source — "
                    + "downmixing to mono (OpenAL positional audio requires mono)", assetId);
            pcm = PcmResampler.downmixToMono(pcm);
            channels = 1;
        }
        return new AudioClip(assetId, imported.format(), sampleRate, channels, pcm, 0f, 0f, false);
    }

    /** Loads a streamed clip (OGG music): no PCM in memory, the streamer decodes chunks. */
    public AudioClip loadStreamed(String assetId, Path file) throws AudioLoadException {
        ImportedAudio imported = importValidated(assetId, file, false);
        if (!imported.format().equals("ogg")) {
            throw new AudioLoadException(assetId, "only OGG music is streamed (WAV music is not supported)");
        }
        return new AudioClip(assetId, "ogg", imported.sampleRate(), imported.channels(),
                new short[0], 0f, (float) imported.durationSeconds(), true);
    }

    /** True when a clip of this length/size should be streamed rather than fully loaded. */
    public static boolean shouldStream(double durationSeconds, int decodedBytes) {
        return durationSeconds > STREAM_ABOVE_SECONDS || decodedBytes > STREAM_ABOVE_BYTES;
    }

    private ImportedAudio importValidated(String assetId, Path file, boolean positional)
            throws AudioLoadException {
        try {
            return AudioImporter.importFile(assetsRoot, file, positional);
        } catch (AssetImportException e) {
            throw new AudioLoadException(assetId, e.getMessage(), e);
        }
    }
}

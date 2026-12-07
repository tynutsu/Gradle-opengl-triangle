package audio;

import java.util.Objects;

/**
 * Audio settings (Chapter 05 §5.8): the values under
 * {@code "audio"} in {@code config/user-settings.json}. Volumes
 * are stored linear (0.0–1.0); the settings UI shows percentages
 * and uses a squared mapping (slider² = linear volume) so the
 * middle of a slider sounds like half volume — a slider at 50%
 * gives a linear volume of 0.25, and that is a named test.
 *
 * <p>Mute is a separate flag from volume 0, so unmuting restores
 * the previous volumes.</p>
 */
public final class AudioSettings {

    /** Chapter 05 §5.8 defaults. */
    public static final float DEFAULT_MASTER = 0.8f;
    public static final float DEFAULT_MUSIC = 0.7f;
    public static final float DEFAULT_SFX = 0.9f;
    public static final float DEFAULT_AMBIENT = 0.7f;
    public static final float DEFAULT_VOICE = 1.0f;

    private float master = DEFAULT_MASTER;
    private float music = DEFAULT_MUSIC;
    private float sfx = DEFAULT_SFX;
    private float ambient = DEFAULT_AMBIENT;
    private float voice = DEFAULT_VOICE;
    private boolean muted;
    private boolean doppler = true;

    public AudioSettings() {
    }

    public AudioSettings(float master, float music, float sfx, float ambient, float voice,
                         boolean muted, boolean doppler) {
        this.master = clamp(master);
        this.music = clamp(music);
        this.sfx = clamp(sfx);
        this.ambient = clamp(ambient);
        this.voice = clamp(voice);
        this.muted = muted;
        this.doppler = doppler;
    }

    /** The squared slider law (§5.4): a slider position 0.0–1.0 becomes a linear volume. */
    public static float sliderToLinear(float slider01) {
        float clamped = Math.min(1f, Math.max(0f, slider01));
        return clamped * clamped;
    }

    /** The inverse of {@link #sliderToLinear}: a linear volume becomes a slider position. */
    public static float linearToSlider(float linear01) {
        return (float) Math.sqrt(Math.min(1f, Math.max(0f, linear01)));
    }

    /** A volume in decibels for display (0 maps to mute, −∞ dB). */
    public static float linearToDb(float linear01) {
        if (linear01 <= 0f) {
            return Float.NEGATIVE_INFINITY;
        }
        return (float) (20.0 * Math.log10(linear01));
    }

    public static float clamp(float volume01) {
        return Math.min(1f, Math.max(0f, volume01));
    }

    public float master() {
        return master;
    }

    public void setMaster(float master) {
        this.master = clamp(master);
    }

    public float music() {
        return music;
    }

    public void setMusic(float music) {
        this.music = clamp(music);
    }

    public float sfx() {
        return sfx;
    }

    public void setSfx(float sfx) {
        this.sfx = clamp(sfx);
    }

    public float ambient() {
        return ambient;
    }

    public void setAmbient(float ambient) {
        this.ambient = clamp(ambient);
    }

    public float voice() {
        return voice;
    }

    public void setVoice(float voice) {
        this.voice = clamp(voice);
    }

    /** The stored volume for a bus (MASTER for {@link AudioBus#MASTER}, and so on). */
    public float volumeFor(AudioBus bus) {
        return switch (bus) {
            case MASTER -> master;
            case MUSIC -> music;
            case SFX -> sfx;
            case AMBIENT -> ambient;
            case VOICE -> voice;
        };
    }

    /** Sets the stored volume for a bus. */
    public void setVolumeFor(AudioBus bus, float volume01) {
        switch (bus) {
            case MASTER -> setMaster(volume01);
            case MUSIC -> setMusic(volume01);
            case SFX -> setSfx(volume01);
            case AMBIENT -> setAmbient(volume01);
            case VOICE -> setVoice(volume01);
        }
    }

    public boolean muted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    /** Doppler on or off (default on; 0.0 disables it — useful for testing, §5.3). */
    public boolean doppler() {
        return doppler;
    }

    public void setDoppler(boolean doppler) {
        this.doppler = doppler;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AudioSettings that)) {
            return false;
        }
        return Float.compare(master, that.master) == 0
                && Float.compare(music, that.music) == 0
                && Float.compare(sfx, that.sfx) == 0
                && Float.compare(ambient, that.ambient) == 0
                && Float.compare(voice, that.voice) == 0
                && muted == that.muted
                && doppler == that.doppler;
    }

    @Override
    public int hashCode() {
        return Objects.hash(master, music, sfx, ambient, voice, muted, doppler);
    }

    @Override
    public String toString() {
        return "AudioSettings{master=" + master + ", music=" + music + ", sfx=" + sfx
                + ", ambient=" + ambient + ", voice=" + voice
                + ", muted=" + muted + ", doppler=" + doppler + "}";
    }
}

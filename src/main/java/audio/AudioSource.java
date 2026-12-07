package audio;

import scene.Component;

/**
 * An audio source: a sound emitter attached to an entity
 * (Chapter 05 §5.3, Chapter 02 §2.3.1). A component holds data
 * only — the {@link AudioSystem} (via {@link AudioManager})
 * holds the logic. The clip is an asset id, never the decoded
 * data, and the bus comes from the soundscape table (§5.9):
 * footsteps are SFX, a lantern hum is AMBIENT, dialogue is
 * VOICE.
 *
 * <p>{@code occlusion} is reserved for the physics system
 * (Chapter 09): a float the physics raycasts will write and
 * the mixer will read (§5.5). It is not Phase 4 — occlusion
 * needs raycasts against the physics world, which does not
 * exist yet — so it defaults to 0 (fully audible) and is
 * ignored by the mixer for now.</p>
 */
public final class AudioSource implements Component {

    private final String clipAssetId;
    private final float volume;
    private final float pitch;
    private final boolean loop;
    private final boolean spatial;
    private final boolean playOnAwake;
    private final float minDistance;
    private final float maxDistance;
    private final float rolloff;
    private final AudioBus bus;
    private final float occlusion;

    public AudioSource(String clipAssetId, float volume, float pitch, boolean loop, boolean spatial,
                       boolean playOnAwake, float minDistance, float maxDistance, float rolloff,
                       AudioBus bus, float occlusion) {
        if (clipAssetId == null || clipAssetId.isBlank()) {
            throw new IllegalArgumentException("An audio source needs a non-blank clip asset id");
        }
        if (volume < 0 || volume > 2f) {
            throw new IllegalArgumentException("Audio source volume must be 0–2, not " + volume);
        }
        if (pitch <= 0 || pitch > 4f) {
            throw new IllegalArgumentException("Audio source pitch must be 0–4, not " + pitch);
        }
        if (minDistance <= 0) {
            throw new IllegalArgumentException("Audio source minDistance must be above 0");
        }
        if (maxDistance < minDistance) {
            throw new IllegalArgumentException(
                    "Audio source maxDistance must be >= minDistance");
        }
        if (rolloff < 0) {
            throw new IllegalArgumentException("Audio source rolloff must be >= 0");
        }
        if (bus == null) {
            throw new IllegalArgumentException("An audio source needs a bus");
        }
        if (occlusion < 0 || occlusion > 1f) {
            throw new IllegalArgumentException("Audio source occlusion must be 0–1");
        }
        this.clipAssetId = clipAssetId;
        this.volume = volume;
        this.pitch = pitch;
        this.loop = loop;
        this.spatial = spatial;
        this.playOnAwake = playOnAwake;
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
        this.rolloff = rolloff;
        this.bus = bus;
        this.occlusion = occlusion;
    }

    /** The simplest source: full volume, normal pitch, SFX bus, spatial, 1 m / 30 m. */
    public AudioSource(String clipAssetId) {
        this(clipAssetId, 1f, 1f, false, true, false, 1f, 30f, 1f, AudioBus.SFX, 0f);
    }

    public String clipAssetId() {
        return clipAssetId;
    }

    public float volume() {
        return volume;
    }

    public float pitch() {
        return pitch;
    }

    public boolean loop() {
        return loop;
    }

    public boolean spatial() {
        return spatial;
    }

    public boolean playOnAwake() {
        return playOnAwake;
    }

    public float minDistance() {
        return minDistance;
    }

    public float maxDistance() {
        return maxDistance;
    }

    public float rolloff() {
        return rolloff;
    }

    public AudioBus bus() {
        return bus;
    }

    /** Reserved for physics occlusion (§5.5); 0 (fully audible) until Chapter 09 exists. */
    public float occlusion() {
        return occlusion;
    }

    // -- copies with one field changed (the details panel edits one field at a time) --

    /** A copy with a different clip asset id. */
    public AudioSource withClip(String clipAssetId) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different volume. */
    public AudioSource withVolume(float volume) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different pitch. */
    public AudioSource withPitch(float pitch) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different loop flag. */
    public AudioSource withLoop(boolean loop) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different spatial flag. */
    public AudioSource withSpatial(boolean spatial) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different playOnAwake flag. */
    public AudioSource withPlayOnAwake(boolean playOnAwake) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different min distance. */
    public AudioSource withMinDistance(float minDistance) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different max distance. */
    public AudioSource withMaxDistance(float maxDistance) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy with a different rolloff. */
    public AudioSource withRolloff(float rolloff) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    /** A copy on a different bus. */
    public AudioSource withBus(AudioBus bus) {
        return new AudioSource(clipAssetId, volume, pitch, loop, spatial, playOnAwake,
                minDistance, maxDistance, rolloff, bus, occlusion);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AudioSource that)) {
            return false;
        }
        return clipAssetId.equals(that.clipAssetId)
                && Float.compare(volume, that.volume) == 0
                && Float.compare(pitch, that.pitch) == 0
                && loop == that.loop
                && spatial == that.spatial
                && playOnAwake == that.playOnAwake
                && Float.compare(minDistance, that.minDistance) == 0
                && Float.compare(maxDistance, that.maxDistance) == 0
                && Float.compare(rolloff, that.rolloff) == 0
                && bus == that.bus
                && Float.compare(occlusion, that.occlusion) == 0;
    }

    @Override
    public int hashCode() {
        int result = clipAssetId.hashCode();
        result = 31 * result + Float.hashCode(volume);
        result = 31 * result + Float.hashCode(pitch);
        result = 31 * result + Boolean.hashCode(loop);
        result = 31 * result + Boolean.hashCode(spatial);
        result = 31 * result + Boolean.hashCode(playOnAwake);
        result = 31 * result + Float.hashCode(minDistance);
        result = 31 * result + Float.hashCode(maxDistance);
        result = 31 * result + Float.hashCode(rolloff);
        result = 31 * result + bus.hashCode();
        result = 31 * result + Float.hashCode(occlusion);
        return result;
    }

    @Override
    public String toString() {
        return "AudioSource{clip='" + clipAssetId + "', volume=" + volume + ", pitch=" + pitch
                + ", loop=" + loop + ", spatial=" + spatial + ", playOnAwake=" + playOnAwake
                + ", min=" + minDistance + ", max=" + maxDistance + ", rolloff=" + rolloff
                + ", bus=" + bus + "}";
    }
}

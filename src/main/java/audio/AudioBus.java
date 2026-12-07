package audio;

/**
 * The five mixer buses (Chapter 05 §5.4), in a fixed hierarchy:
 * {@code MASTER} is the parent of every other bus. The effective
 * volume of a source is its bus volume × its parent volume × the
 * source volume × the distance attenuation (for spatial sources).
 *
 * <p>Priority, for source stealing when the 32-source budget is
 * exceeded (Chapter 05 §5.4): {@code VOICE} is never stolen,
 * then one-shot {@code SFX}, then {@code AMBIENT}; streamed
 * {@code MUSIC} is never stolen.</p>
 */
public enum AudioBus {
    MASTER(null),
    MUSIC(MASTER),
    SFX(MASTER),
    AMBIENT(MASTER),
    VOICE(MASTER);

    private final AudioBus parent;

    AudioBus(AudioBus parent) {
        this.parent = parent;
    }

    /** The parent bus, or null for MASTER. */
    public AudioBus parent() {
        return parent;
    }

    /** True for MUSIC — streamed music is never stolen (§5.4). */
    public boolean neverStolen() {
        return this == MUSIC || this == VOICE;
    }
}

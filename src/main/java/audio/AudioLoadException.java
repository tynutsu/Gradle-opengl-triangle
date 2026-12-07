package audio;

/**
 * A named audio-load failure (Chapter 05 §5.10): a corrupt OGG,
 * an unknown format, a zero-duration clip. The game continues
 * without that clip (silence + WARN), never a crash.
 */
public final class AudioLoadException extends Exception {

    private final String assetId;

    public AudioLoadException(String assetId, String message) {
        super(message);
        this.assetId = assetId;
    }

    public AudioLoadException(String assetId, String message, Throwable cause) {
        super(message, cause);
        this.assetId = assetId;
    }

    /** The asset id that failed to load. */
    public String assetId() {
        return assetId;
    }
}

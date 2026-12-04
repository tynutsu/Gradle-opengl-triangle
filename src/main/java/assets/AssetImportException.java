package assets;

/**
 * A named import failure (Chapter 13 §13.1): a broken asset
 * produces a named error — the asset id and the reason — never a
 * crash and never a silent placeholder. The message always names
 * the file, so an artist can find the broken asset from the log
 * alone.
 */
public final class AssetImportException extends Exception {

    private final String assetId;

    public AssetImportException(String assetId, String reason) {
        super("Cannot import asset '" + assetId + "': " + reason);
        this.assetId = assetId;
    }

    public AssetImportException(String assetId, String reason, Throwable cause) {
        super("Cannot import asset '" + assetId + "': " + reason, cause);
        this.assetId = assetId;
    }

    /** The id of the asset that failed to import. */
    public String assetId() {
        return assetId;
    }
}

package assets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the canonical asset-id rule (Chapter 13 §13.1a).
 * No files on disk. Fails if a file asset can take a built-in
 * prefixed id, or if a path outside assets/ becomes an id.
 */
@Tag("unit")
public class AssetIdTest {

    @Test
    void canonicalIdIsThePathRelativeToAssets() {
        assertEquals("textures/brick.png",
                AssetId.canonical(Paths.get("assets"), Paths.get("assets/textures/brick.png")));
        assertEquals("audio/sfx/door.ogg",
                AssetId.canonical(Paths.get("assets"), Paths.get("assets/audio/sfx/door.ogg")));
    }

    @Test
    void fileOutsideAssetsHasNoCanonicalId() {
        assertThrows(IllegalArgumentException.class,
                () -> AssetId.canonical(Paths.get("assets"), Paths.get("other/brick.png")));
    }

    @Test
    void prefixedBuiltInIdsAreNotFileAssetIds() {
        assertFalse(AssetId.isValid("primitive:triangle"));
        assertFalse(AssetId.isValid("material:white"));
        assertFalse(AssetId.isValid("audio:sfx/click"));
        assertThrows(IllegalArgumentException.class, () -> AssetId.validate("primitive:triangle"));
    }

    @Test
    void absolutePathsBackslashesAndDotDotAreRejected() {
        assertFalse(AssetId.isValid("/textures/brick.png"));
        assertFalse(AssetId.isValid("textures\\brick.png"));
        assertFalse(AssetId.isValid("../brick.png"));
        assertFalse(AssetId.isValid(""));
        assertFalse(AssetId.isValid("   "));
    }

    @Test
    void builtInIdsAreRecognisedAndNeverReportedMissing() {
        assertTrue(AssetId.isBuiltIn("primitive:triangle"));
        assertTrue(AssetId.isBuiltIn("material:white"));
        assertTrue(AssetId.isBuiltIn("audio:sfx/click"));
        assertFalse(AssetId.isBuiltIn("textures/brick.png"));
    }
}

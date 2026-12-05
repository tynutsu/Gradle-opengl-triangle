package renderEngine;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class SdfFontAtlasTest {

    @Test
    void bundledAtlasContainsRomanianTextAndBuildsGlyphGeometry() {
        SdfFontAtlas atlas = SdfFontAtlas.loadBundled();
        String sample = "Școala înțeleaptă";
        sample.codePoints().forEach(codePoint -> assertTrue(atlas.contains(codePoint),
                "Missing Romanian glyph U+" + Integer.toHexString(codePoint)));

        var mesh = atlas.meshData(sample, 0.4f, codePoint -> {
            throw new AssertionError("Unexpected missing glyph U+" + Integer.toHexString(codePoint));
        });
        assertNotNull(mesh);
        long visibleGlyphs = sample.codePoints().filter(codePoint -> !Character.isWhitespace(codePoint)).count();
        assertEquals(visibleGlyphs * 6, mesh.vertexCount());
    }

    @Test
    void unsupportedCodePointsUseTheReplacementGlyphAndAreReported() {
        SdfFontAtlas atlas = SdfFontAtlas.loadBundled();
        Set<Integer> missing = new HashSet<>();
        var mesh = atlas.meshData("A🙂", 0.4f, missing::add);

        assertTrue(missing.contains(0x1F642));
        assertNotNull(mesh);
        assertEquals(12, mesh.vertexCount());
    }

    @Test
    void distanceFieldSeparatesInsideFromOutside() {
        BufferedImage mask = new BufferedImage(9, 9, BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 3; y <= 5; y++) {
            for (int x = 3; x <= 5; x++) {
                mask.getRaster().setSample(x, y, 0, 255);
            }
        }

        byte[] field = SdfFontAtlas.signedDistanceField(mask);

        assertTrue(Byte.toUnsignedInt(field[4 * 9 + 4]) > 128);
        assertTrue(Byte.toUnsignedInt(field[0]) < 128);
        assertFalse(Byte.toUnsignedInt(field[0]) == Byte.toUnsignedInt(field[4 * 9 + 4]));
    }
}

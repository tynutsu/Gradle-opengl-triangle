package renderEngine;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;

import core.render.RenderBackend;

/**
 * Builds a single-channel signed-distance atlas from the bundled TrueType font.
 *
 * <p>Public since the 2026-12-07 editor UI polish: the UI toolkit needs
 * real text measurement ({@link #textWidth}) instead of guessing
 * {@code length * 8} per character, and the renderer is not the only
 * caller that measures.
 */
public final class SdfFontAtlas {

    static final String FONT_RESOURCE = "/fonts/dejavu/DejaVuSans.ttf";

    private static final int FONT_SIZE = 42;
    private static final int CELL_SIZE = 64;
    private static final int COLUMNS = 16;
    private static final int DISTANCE_RANGE = 8;
    private static final int BASELINE = 48;
    private static final int REPLACEMENT_CHARACTER = 0x25A1;

    private final int width;
    private final int height;
    private final ByteBuffer pixels;
    private final float ascent;
    private final float lineHeight;
    private final Map<Integer, Glyph> glyphs;

    private SdfFontAtlas(int width, int height, ByteBuffer pixels, float ascent, float lineHeight,
                         Map<Integer, Glyph> glyphs) {
        this.width = width;
        this.height = height;
        this.pixels = pixels;
        this.ascent = ascent;
        this.lineHeight = lineHeight;
        this.glyphs = Map.copyOf(glyphs);
    }

    /** Loads the bundled DejaVu Sans atlas. */
    public static SdfFontAtlas loadBundled() {
        try (InputStream input = SdfFontAtlas.class.getResourceAsStream(FONT_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("Required font resource is missing: " + FONT_RESOURCE);
            }
            return bake(input);
        } catch (IOException | FontFormatException e) {
            throw new IllegalStateException("Cannot load required font resource " + FONT_RESOURCE, e);
        }
    }

    static SdfFontAtlas bake(InputStream input) throws IOException, FontFormatException {
        Font font = Font.createFont(Font.TRUETYPE_FONT, input).deriveFont((float) FONT_SIZE);
        FontRenderContext renderContext =
                new FontRenderContext(new AffineTransform(), true, true);
        LineMetrics metrics = font.getLineMetrics("Ag", renderContext);
        ArrayList<Integer> codePoints = supportedCodePoints();
        int rows = (codePoints.size() + COLUMNS - 1) / COLUMNS;
        int atlasWidth = COLUMNS * CELL_SIZE;
        int atlasHeight = rows * CELL_SIZE;
        byte[] atlasPixels = new byte[atlasWidth * atlasHeight];
        Map<Integer, Glyph> glyphs = new HashMap<>();

        for (int index = 0; index < codePoints.size(); index++) {
            int codePoint = codePoints.get(index);
            if (!font.canDisplay(codePoint)) {
                throw new IllegalStateException("Bundled font does not contain required glyph U+"
                        + Integer.toHexString(codePoint).toUpperCase(java.util.Locale.ROOT));
            }
            int cellX = index % COLUMNS * CELL_SIZE;
            int cellY = index / COLUMNS * CELL_SIZE;
            GlyphVector vector = font.createGlyphVector(renderContext,
                    new String(Character.toChars(codePoint)));
            Rectangle2D bounds = vector.getGlyphVisualBounds(0).getBounds2D();
            float advance = vector.getGlyphMetrics(0).getAdvanceX();
            if (bounds.isEmpty()) {
                glyphs.put(codePoint, new Glyph(advance, 0, 0, 0, 0,
                        cellX, cellY, cellX, cellY, atlasWidth, atlasHeight));
                continue;
            }

            BufferedImage mask = new BufferedImage(CELL_SIZE, CELL_SIZE, BufferedImage.TYPE_BYTE_GRAY);
            Graphics2D graphics = mask.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                graphics.setColor(Color.WHITE);
                float originX = (float) (CELL_SIZE / 2.0 - bounds.getCenterX());
                graphics.drawGlyphVector(vector, originX, BASELINE);
            } finally {
                graphics.dispose();
            }

            int glyphLeft = (int) Math.floor((CELL_SIZE / 2.0 - bounds.getWidth() / 2.0)
                    - DISTANCE_RANGE);
            int glyphRight = (int) Math.ceil((CELL_SIZE / 2.0 + bounds.getWidth() / 2.0)
                    + DISTANCE_RANGE);
            int glyphTop = Math.max(0, (int) Math.floor(BASELINE + bounds.getY() - DISTANCE_RANGE));
            int glyphBottom = Math.min(CELL_SIZE,
                    (int) Math.ceil(BASELINE + bounds.getMaxY() + DISTANCE_RANGE));
            glyphLeft = Math.max(0, glyphLeft);
            glyphRight = Math.min(CELL_SIZE, glyphRight);

            byte[] distanceField = signedDistanceField(mask);
            for (int y = 0; y < CELL_SIZE; y++) {
                System.arraycopy(distanceField, y * CELL_SIZE, atlasPixels,
                        (cellY + y) * atlasWidth + cellX, CELL_SIZE);
            }
            glyphs.put(codePoint, new Glyph(advance,
                    glyphLeft - (float) (CELL_SIZE / 2.0 - bounds.getCenterX()),
                    BASELINE - glyphTop, glyphRight - glyphLeft, glyphBottom - glyphTop,
                    cellX + glyphLeft, cellY + glyphTop,
                    cellX + glyphRight, cellY + glyphBottom, atlasWidth, atlasHeight));
        }

        ByteBuffer rgba = ByteBuffer.allocateDirect(atlasWidth * atlasHeight * 4);
        for (byte distance : atlasPixels) {
            rgba.put(distance).put(distance).put(distance).put((byte) 0xFF);
        }
        rgba.flip();
        return new SdfFontAtlas(atlasWidth, atlasHeight, rgba,
                metrics.getAscent(), metrics.getHeight(), glyphs);
    }

    /**
     * The width of {@code text} rendered at {@code sizePx}, in the
     * same units as {@link #meshData} lays it out: glyph advances
     * summed at {@code sizePx / lineHeight} scale. A missing glyph
     * counts as the replacement glyph; a tab counts as four spaces;
     * a newline starts a new line, so multi-line text measures its
     * longest line. Never negative; an empty string is 0.
     */
    public float textWidth(String text, float sizePx) {
        if (text == null || text.isEmpty() || sizePx <= 0) {
            return 0;
        }
        float scale = sizePx / lineHeight;
        float spaceAdvance = glyphs.get((int) ' ').advance();
        float cursorX = 0;
        float widest = 0;
        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (codePoint == '\n') {
                widest = Math.max(widest, cursorX);
                cursorX = 0;
                continue;
            }
            if (codePoint == '\t') {
                cursorX += spaceAdvance * scale * 4;
                continue;
            }
            Glyph glyph = glyphs.get(codePoint);
            if (glyph == null) {
                glyph = glyphs.get(REPLACEMENT_CHARACTER);
            }
            cursorX += glyph.advance() * scale;
        }
        return Math.max(widest, cursorX);
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    ByteBuffer pixels() {
        return pixels.duplicate();
    }

    float ascent() {
        return ascent;
    }

    float lineHeight() {
        return lineHeight;
    }

    boolean contains(int codePoint) {
        return glyphs.containsKey(codePoint);
    }

    int glyphCount() {
        return glyphs.size();
    }

    RenderBackend.MeshData meshData(String text, float worldHeight, IntConsumer missingGlyph) {
        float scale = worldHeight / lineHeight;
        float cursorX = 0;
        float baselineY = 0;
        float spaceAdvance = glyphs.get((int) ' ').advance();
        int estimatedVertices = text.codePointCount(0, text.length()) * 18;
        float[] positions = new float[estimatedVertices];
        float[] uvs = new float[estimatedVertices / 3 * 2];
        int positionOffset = 0;
        int uvOffset = 0;

        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (codePoint == '\r') {
                if (offset < text.length() && text.charAt(offset) == '\n') {
                    offset++;
                }
                codePoint = '\n';
            }
            if (codePoint == '\n') {
                cursorX = 0;
                baselineY -= lineHeight * scale;
                continue;
            }
            if (codePoint == '\t') {
                cursorX += spaceAdvance * scale * 4;
                continue;
            }

            Glyph glyph = glyphs.get(codePoint);
            if (glyph == null) {
                missingGlyph.accept(codePoint);
                glyph = glyphs.get(REPLACEMENT_CHARACTER);
            }
            if (glyph.width() > 0 && glyph.height() > 0) {
                float left = cursorX + glyph.bearingX() * scale;
                float top = baselineY + glyph.bearingY() * scale;
                float right = left + glyph.width() * scale;
                float bottom = top - glyph.height() * scale;
                float u0 = glyph.u0();
                float u1 = glyph.u1();
                float vTop = glyph.vTop();
                float vBottom = glyph.vBottom();
                positionOffset = putVertex(positions, positionOffset, left, bottom, 0);
                positionOffset = putVertex(positions, positionOffset, right, bottom, 0);
                positionOffset = putVertex(positions, positionOffset, right, top, 0);
                positionOffset = putVertex(positions, positionOffset, left, bottom, 0);
                positionOffset = putVertex(positions, positionOffset, right, top, 0);
                positionOffset = putVertex(positions, positionOffset, left, top, 0);
                uvOffset = putUv(uvs, uvOffset, u0, vBottom);
                uvOffset = putUv(uvs, uvOffset, u1, vBottom);
                uvOffset = putUv(uvs, uvOffset, u1, vTop);
                uvOffset = putUv(uvs, uvOffset, u0, vBottom);
                uvOffset = putUv(uvs, uvOffset, u1, vTop);
                uvOffset = putUv(uvs, uvOffset, u0, vTop);
            }
            cursorX += glyph.advance() * scale;
        }

        if (positionOffset == 0) {
            return null;
        }
        return new RenderBackend.MeshData(
                java.util.Arrays.copyOf(positions, positionOffset),
                null,
                java.util.Arrays.copyOf(uvs, uvOffset),
                null);
    }

    static byte[] signedDistanceField(BufferedImage mask) {
        int width = mask.getWidth();
        int height = mask.getHeight();
        boolean[] inside = new boolean[width * height];
        boolean hasInside = false;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean pixel = mask.getRaster().getSample(x, y, 0) >= 128;
                inside[y * width + x] = pixel;
                hasInside |= pixel;
            }
        }
        byte[] result = new byte[inside.length];
        if (!hasInside) {
            return result;
        }
        float[] distanceToInside = distanceTransform(inside, true, width, height);
        float[] distanceToOutside = distanceTransform(inside, false, width, height);
        for (int index = 0; index < inside.length; index++) {
            float signedDistance = inside[index]
                    ? distanceToOutside[index] - 0.5f
                    : 0.5f - distanceToInside[index];
            float normalized = Math.clamp(0.5f + signedDistance / (2 * DISTANCE_RANGE), 0, 1);
            result[index] = (byte) Math.round(normalized * 255);
        }
        return result;
    }

    private static float[] distanceTransform(boolean[] inside, boolean targetInside, int width, int height) {
        float infinity = width + height;
        float[] distance = new float[inside.length];
        for (int index = 0; index < inside.length; index++) {
            distance[index] = inside[index] == targetInside ? 0 : infinity;
        }
        float diagonal = (float) Math.sqrt(2);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                float value = distance[index];
                if (x > 0) {
                    value = Math.min(value, distance[index - 1] + 1);
                }
                if (y > 0) {
                    value = Math.min(value, distance[index - width] + 1);
                    if (x > 0) {
                        value = Math.min(value, distance[index - width - 1] + diagonal);
                    }
                    if (x + 1 < width) {
                        value = Math.min(value, distance[index - width + 1] + diagonal);
                    }
                }
                distance[index] = value;
            }
        }
        for (int y = height - 1; y >= 0; y--) {
            for (int x = width - 1; x >= 0; x--) {
                int index = y * width + x;
                float value = distance[index];
                if (x + 1 < width) {
                    value = Math.min(value, distance[index + 1] + 1);
                }
                if (y + 1 < height) {
                    value = Math.min(value, distance[index + width] + 1);
                    if (x > 0) {
                        value = Math.min(value, distance[index + width - 1] + diagonal);
                    }
                    if (x + 1 < width) {
                        value = Math.min(value, distance[index + width + 1] + diagonal);
                    }
                }
                distance[index] = value;
            }
        }
        return distance;
    }

    private static ArrayList<Integer> supportedCodePoints() {
        ArrayList<Integer> result = new ArrayList<>();
        for (int codePoint = 32; codePoint <= 126; codePoint++) {
            result.add(codePoint);
        }
        for (int codePoint = 0x00A0; codePoint <= 0x00FF; codePoint++) {
            result.add(codePoint);
        }
        for (int codePoint = 0x0100; codePoint <= 0x017F; codePoint++) {
            result.add(codePoint);
        }
        result.add(0x0218);
        result.add(0x0219);
        result.add(0x021A);
        result.add(0x021B);
        result.add(REPLACEMENT_CHARACTER);
        return result;
    }

    private static int putVertex(float[] positions, int offset, float x, float y, float z) {
        positions[offset] = x;
        positions[offset + 1] = y;
        positions[offset + 2] = z;
        return offset + 3;
    }

    private static int putUv(float[] uvs, int offset, float u, float v) {
        uvs[offset] = u;
        uvs[offset + 1] = v;
        return offset + 2;
    }

    private record Glyph(float advance, float bearingX, float bearingY, float width, float height,
                         int x0, int y0, int x1, int y1, int atlasWidth, int atlasHeight) {
        float u0() {
            return (float) x0 / atlasWidth;
        }

        float vTop() {
            return (float) y0 / atlasHeight;
        }

        float u1() {
            return (float) x1 / atlasWidth;
        }

        float vBottom() {
            return (float) y1 / atlasHeight;
        }
    }
}

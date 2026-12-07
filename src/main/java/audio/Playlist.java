package audio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A music playlist (Chapter 05 §5.6): an ordered list of clip
 * ids, a shuffle flag, and a gap in seconds between tracks.
 * This is data, in {@code assets/audio/playlists/*.json}, not
 * code. Shuffle uses a seeded random so it is deterministic in
 * tests; the menu playlist shuffles, the game playlist is
 * ordered.
 */
public final class Playlist {

    private final String name;
    private final List<String> clipIds;
    private final boolean shuffle;
    private final float gapSeconds;
    private final List<String> order;
    private int index;

    public Playlist(String name, List<String> clipIds, boolean shuffle, float gapSeconds) {
        this(name, clipIds, shuffle, gapSeconds, new Random());
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Loads a playlist from a JSON file:
     * {@code {"name": "...", "clips": ["audio/music/a.ogg", ...],
     * "shuffle": false, "gapSeconds": 0}}. A malformed file is a
     * named failure — the caller warns and continues without
     * that playlist, never a crash on a typo.
     */
    public static Playlist load(Path path) throws AudioLoadException {
        JsonNode root;
        try {
            root = MAPPER.readTree(Files.newInputStream(path));
        } catch (IOException e) {
            throw new AudioLoadException(path.toString(), "cannot read playlist: " + e.getMessage(), e);
        }
        if (root == null || !root.isObject()) {
            throw new AudioLoadException(path.toString(), "playlist must be a JSON object");
        }
        String name = textField(root, "name", path);
        JsonNode clips = root.get("clips");
        if (clips == null || !clips.isArray() || clips.isEmpty()) {
            throw new AudioLoadException(path.toString(), "playlist needs a non-empty \"clips\" array");
        }
        List<String> clipIds = new ArrayList<>();
        for (JsonNode clip : clips) {
            if (!clip.isTextual() || clip.asText().isBlank()) {
                throw new AudioLoadException(path.toString(),
                        "playlist clips must be non-blank asset ids");
            }
            clipIds.add(clip.asText());
        }
        boolean shuffle = root.has("shuffle") && root.get("shuffle").asBoolean(false);
        float gapSeconds = root.has("gapSeconds") ? (float) root.get("gapSeconds").asDouble(0) : 0f;
        try {
            return new Playlist(name, clipIds, shuffle, gapSeconds);
        } catch (IllegalArgumentException e) {
            throw new AudioLoadException(path.toString(), e.getMessage(), e);
        }
    }

    private static String textField(JsonNode root, String field, Path path) throws AudioLoadException {
        JsonNode node = root.get(field);
        if (node == null || !node.isTextual() || node.asText().isBlank()) {
            throw new AudioLoadException(path.toString(),
                    "playlist needs a non-blank \"" + field + "\"");
        }
        return node.asText();
    }

    /** Creates a playlist with a given random source (seeded in tests for determinism). */
    public Playlist(String name, List<String> clipIds, boolean shuffle, float gapSeconds, Random random) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A playlist needs a non-blank name");
        }
        if (clipIds == null || clipIds.isEmpty()) {
            throw new IllegalArgumentException("A playlist needs at least one clip");
        }
        if (gapSeconds < 0) {
            throw new IllegalArgumentException("Playlist gap must be >= 0 seconds");
        }
        this.name = name;
        this.clipIds = List.copyOf(clipIds);
        this.shuffle = shuffle;
        this.gapSeconds = gapSeconds;
        this.order = new ArrayList<>(clipIds);
        if (shuffle) {
            Collections.shuffle(this.order, random);
        }
        this.index = 0;
    }

    public String name() {
        return name;
    }

    public List<String> clipIds() {
        return clipIds;
    }

    public boolean shuffle() {
        return shuffle;
    }

    public float gapSeconds() {
        return gapSeconds;
    }

    /** The clip id to play next, advancing the position (wrapping around). */
    public String next() {
        String clipId = order.get(index);
        index = (index + 1) % order.size();
        return clipId;
    }

    /** The play order (shuffled when {@link #shuffle} is true). */
    public List<String> order() {
        return List.copyOf(order);
    }

    /** Resets the position to the first track. */
    public void reset() {
        index = 0;
    }
}

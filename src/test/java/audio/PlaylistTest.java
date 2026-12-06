package audio;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: playlists (Chapter 05 §5.6, §5.10). Ordered
 * playlists play in order and wrap; shuffled playlists are
 * deterministic with a seeded random; the JSON file format
 * loads, and a malformed file is a named failure.
 */
@Tag("unit")
public class PlaylistTest {

    @Test
    void orderedPlaylistPlaysInOrderAndWraps() {
        Playlist playlist = new Playlist("game",
                List.of("a.ogg", "b.ogg", "c.ogg"), false, 0f);
        assertEquals("a.ogg", playlist.next());
        assertEquals("b.ogg", playlist.next());
        assertEquals("c.ogg", playlist.next());
        assertEquals("a.ogg", playlist.next());
    }

    @Test
    void shuffleIsDeterministicWithSeed() {
        List<String> clips = List.of("a.ogg", "b.ogg", "c.ogg", "d.ogg", "e.ogg");
        Playlist first = new Playlist("menu", clips, true, 0f, new Random(42));
        Playlist second = new Playlist("menu", clips, true, 0f, new Random(42));
        assertEquals(first.order(), second.order());
        assertEquals(clips.size(), first.order().size());
        assertTrue(first.order().containsAll(clips));
    }

    @Test
    void resetRestartsFromFirstTrack() {
        Playlist playlist = new Playlist("game", List.of("a.ogg", "b.ogg"), false, 0f);
        playlist.next();
        playlist.next();
        playlist.reset();
        assertEquals("a.ogg", playlist.next());
    }

    @Test
    void loadsMenuPlaylistFromJson() throws Exception {
        Playlist playlist = Playlist.load(
                Path.of("assets", "audio", "playlists", "menu.json"));
        assertEquals("menu", playlist.name());
        assertTrue(playlist.shuffle());
        assertEquals(2, playlist.clipIds().size());
        assertTrue(playlist.clipIds().contains("audio/music/menu-theme.ogg"));
    }

    @Test
    void loadsGamePlaylistFromJson() throws Exception {
        Playlist playlist = Playlist.load(
                Path.of("assets", "audio", "playlists", "game.json"));
        assertEquals("game", playlist.name());
        assertEquals(List.of("audio/music/game-theme.ogg"), playlist.clipIds());
        assertEquals("audio/music/game-theme.ogg", playlist.next());
    }

    @Test
    void malformedPlaylistIsANamedFailure(@TempDir Path temp) throws Exception {
        Path empty = temp.resolve("empty.json");
        Files.writeString(empty, "{\"name\": \"x\", \"clips\": []}");
        assertThrows(AudioLoadException.class, () -> Playlist.load(empty));
        Path noName = temp.resolve("noname.json");
        Files.writeString(noName, "{\"clips\": [\"a.ogg\"]}");
        assertThrows(AudioLoadException.class, () -> Playlist.load(noName));
        Path notJson = temp.resolve("bad.json");
        Files.writeString(notJson, "not json at all");
        assertThrows(AudioLoadException.class, () -> Playlist.load(notJson));
    }

    @Test
    void emptyClipListRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Playlist("x", List.of(), false, 0f));
        assertThrows(IllegalArgumentException.class,
                () -> new Playlist("x", List.of("a.ogg"), false, -1f));
    }
}

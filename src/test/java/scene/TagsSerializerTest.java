package scene;

import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the Tags component (Chapter 15 §15.6) — the
 * ROOF tag round-trips through scene JSON, tags normalise to
 * lower-case, and malformed tags are load errors. Pure
 * serialiser logic; no GL context.
 */
@Tag("unit")
class TagsSerializerTest {

    @Test
    void roofTagRoundTripsThroughJson() throws Exception {
        Scene scene = new Scene("Tags Round Trip");
        Entity roof = scene.createEntity("Roof");
        scene.addComponent(roof, new Transform(new Vec3(0, 3, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(roof, new Tags(Tags.ROOF));

        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.fromJson(serializer.toJson(scene));

        Tags tags = loaded.getComponent(loaded.getEntity(1), Tags.class);
        assertTrue(tags.has(Tags.ROOF));
        assertTrue(tags.has("roof"));
        assertFalse(tags.has("wall"));
    }

    @Test
    void tagsNormaliseToLowerCase() {
        Tags tags = new Tags("Roof", "WALL");
        assertTrue(tags.has("roof"));
        assertTrue(tags.has("wall"));
        assertEquals(Set.of("roof", "wall"), tags.tags());
    }

    @Test
    void blankTagIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Tags(""));
        assertThrows(IllegalArgumentException.class, () -> new Tags("roof", "  "));
    }

    @Test
    void tagsParseFromJson() throws Exception {
        String json = """
                {
                  "format": "engine-scene",
                  "formatVersion": 1,
                  "name": "Tagged",
                  "entities": [
                    {"id": 1, "name": "R", "components": {"Tags": {"tags": ["roof", "North"]}}}
                  ]
                }
                """;
        Scene loaded = new SceneSerializer().fromJson(json);
        Tags tags = loaded.getComponent(loaded.getEntity(1), Tags.class);
        assertTrue(tags.has(Tags.ROOF));
        assertTrue(tags.has("north"));
    }

    @Test
    void tagsWithoutAnArrayIsALoadError() {
        String json = """
                {
                  "format": "engine-scene",
                  "formatVersion": 1,
                  "name": "Bad Tags",
                  "entities": [
                    {"id": 1, "name": "R", "components": {"Tags": {"tags": "roof"}}}
                  ]
                }
                """;
        assertThrows(SceneLoadException.class, () -> new SceneSerializer().fromJson(json));
    }
}

package scene;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: the .scene.json format — round-trips, rejection
 * rules, defaults, unknown-component preservation. No GL context;
 * files are temporary, except the shipped scene files, which are
 * read from the repo. Fails if a save/load round-trip loses data,
 * if a corrupt scene loads anyway, or if a save is not
 * byte-identical.
 */
@Tag("unit")
public class SceneSerializerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path temp;

    @Test
    void roundTripPreservesEveryField() throws Exception {
        Scene scene = buildScene();
        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.fromJson(serializer.toJson(scene));

        assertEquals("Round Trip", loaded.name());
        assertEquals(2, loaded.entityCount());
        Entity a = loaded.getEntity(1);
        assertEquals("Triangle_A", loaded.nameOf(a));
        Transform transformA = loaded.getComponent(a, Transform.class);
        assertEquals(new Vec3(1, 2, 3), transformA.position());
        assertEquals(new Vec3(0, 90, 0), transformA.rotationEulerDegrees());
        assertEquals(new Vec3(2, 2, 2), transformA.scale());
        assertEquals(new MeshRenderer("primitive:triangle", "material:white", true, 0),
                loaded.getComponent(a, MeshRenderer.class));
        Entity b = loaded.getEntity(2);
        assertEquals(new Parent(1), loaded.getComponent(b, Parent.class));
        assertEquals("{\"custom\":[1,2]}",
                loaded.unknownComponents(b).get("Experimental").toString());
        assertEquals("{\"grid\":true}", loaded.editorBlock().toString());
    }

    @Test
    void saveLoadSaveIsByteIdentical() throws Exception {
        Scene scene = buildScene();
        SceneSerializer serializer = new SceneSerializer();
        Path file = temp.resolve("scene.scene.json");
        serializer.save(scene, file);
        Scene loaded = serializer.load(file);
        Path second = temp.resolve("scene-again.scene.json");
        serializer.save(loaded, second);
        assertEquals(Files.readString(file), Files.readString(second),
                "Saving a loaded scene must produce byte-identical output");
        assertTrue(Files.notExists(temp.resolve("scene.scene.json.tmp")),
                "No temporary file may be left behind by a save");
    }

    @Test
    void shippedTriangleSceneIsCanonical() throws Exception {
        // The shipped files are written in the serializer's own
        // canonical form, so loading and saving one must not change
        // a single byte — a hand-edited scene stays clean in git.
        Path shipped = Paths.get("assets", "scenes", "triangle.scene.json");
        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.load(shipped);
        Path out = temp.resolve("triangle.scene.json");
        serializer.save(loaded, out);
        assertEquals(Files.readString(shipped), Files.readString(out));
    }

    @Test
    void shippedThreeTrianglesSceneIsCanonical() throws Exception {
        Path shipped = Paths.get("assets", "scenes", "three-triangles.scene.json");
        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.load(shipped);
        assertEquals(3, loaded.entityCount());
        assertEquals(new Vec3(-0.6f, 0, 0),
                loaded.getComponent(loaded.getEntity(1), Transform.class).position());
        assertEquals(new Vec3(0.5f, 0.5f, 0.5f),
                loaded.getComponent(loaded.getEntity(2), Transform.class).scale());
        assertEquals(new Vec3(2, 2, 2),
                loaded.getComponent(loaded.getEntity(3), Transform.class).scale());
        Path out = temp.resolve("three-triangles.scene.json");
        serializer.save(loaded, out);
        assertEquals(Files.readString(shipped), Files.readString(out));
    }

    @Test
    void shippedSpatialProbeSceneIsBakedAndCanonical() throws Exception {
        Path shipped = Paths.get("assets", "scenes", "spatial-probes.scene.json");
        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.load(shipped);
        assertEquals(8, loaded.entityCount());
        assertEquals(3, loaded.entitiesWith(IrradianceProbe.class).size());
        for (Entity entity : loaded.entitiesWith(IrradianceProbe.class)) {
            assertTrue(loaded.getComponent(entity, IrradianceProbe.class).isBaked(),
                    "the runnable example must contain baked probe coefficients");
        }
        Path out = temp.resolve("spatial-probes.scene.json");
        serializer.save(loaded, out);
        assertEquals(Files.readString(shipped), Files.readString(out));
    }

    @Test
    void unknownFormatVersionIsRejectedNamingTheVersion() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format": "engine-scene", "formatVersion": 99, "name": "X", "entities": []}
                        """));
        assertTrue(error.getMessage().contains("99"), error.getMessage());
        assertTrue(error.getMessage().contains("1"), error.getMessage());
    }

    @Test
    void missingFormatVersionIsRejected() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format": "engine-scene", "name": "X", "entities": []}
                        """));
        assertTrue(error.getMessage().contains("formatVersion"), error.getMessage());
    }

    @Test
    void duplicateIdIsRejected() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                          {"id": 1, "name": "A", "components": {}},
                          {"id": 1, "name": "B", "components": {}}
                        ]}
                        """));
        assertTrue(error.getMessage().contains("Duplicate entity id 1"), error.getMessage());
    }

    @Test
    void duplicateNameIsRejected() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                          {"id": 1, "name": "A", "components": {}},
                          {"id": 2, "name": "A", "components": {}}
                        ]}
                        """));
        assertTrue(error.getMessage().contains("Duplicate entity name 'A'"), error.getMessage());
    }

    @Test
    void danglingParentIsRejectedNamingTheEntity() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                          {"id": 1, "name": "Orphan", "components": {"Parent": {"parentId": 99}}}
                        ]}
                        """));
        assertTrue(error.getMessage().contains("Orphan"), error.getMessage());
        assertTrue(error.getMessage().contains("99"), error.getMessage());
    }

    @Test
    void parentCycleIsRejected() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                          {"id": 1, "name": "A", "components": {"Parent": {"parentId": 2}}},
                          {"id": 2, "name": "B", "components": {"Parent": {"parentId": 1}}}
                        ]}
                        """));
        assertTrue(error.getMessage().contains("cycle"), error.getMessage());
    }

    @Test
    void zeroScaleIsRejected() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                          {"id": 1, "name": "Flat", "components": {
                            "Transform": {"position": [0, 0, 0], "rotation": [0, 0, 0], "scale": [1, 0, 1]}
                          }}
                        ]}
                        """));
        assertTrue(error.getMessage().contains("zero"), error.getMessage());
    }

    @Test
    void invalidJsonIsRejected() {
        assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("{ this is not json"));
    }

    @Test
    void missingFileIsRejected() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().load(temp.resolve("no-such-scene.scene.json")));
        assertTrue(error.getMessage().contains("no-such-scene"), error.getMessage());
    }

    @Test
    void unknownComponentLoadsAndResavesVerbatim() throws Exception {
        Scene scene = new SceneSerializer().fromJson("""
                {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                  {"id": 1, "name": "Lantern", "components": {
                    "Transform": {"position": [0, 0, 0], "rotation": [0, 0, 0], "scale": [1, 1, 1]},
                    "Experimental": {"custom": [1, 0.8, 0.6], "intensity": 2.5}
                  }}
                ]}
                """);
        JsonNode unknown = scene.unknownComponents(scene.getEntity(1)).get("Experimental");
        assertEquals(1, unknown.get("custom").get(0).asInt());
        assertEquals(2.5, unknown.get("intensity").asDouble(), 1e-9);
        String saved = new SceneSerializer().toJson(scene);
        JsonNode savedUnknown = MAPPER.readTree(saved).get("entities").get(0)
                .get("components").get("Experimental");
        assertEquals(unknown, savedUnknown, "Unknown components must re-save verbatim");
    }

    @Test
    void irradianceProbePlacementAndBakedCoefficientsRoundTrip() throws Exception {
        Scene scene = new Scene("Probe Round Trip");
        Entity probeEntity = scene.createEntity("Probe");
        scene.addComponent(probeEntity, new Transform(new Vec3(1, 2, 3), Vec3.ZERO, Vec3.ONE));
        float[] coefficients = new float[IrradianceProbe.DATA_SIZE];
        for (int i = 0; i < coefficients.length; i++) {
            coefficients[i] = (i - 8) * 0.125f;
        }
        IrradianceProbe probe = new IrradianceProbe(4.5f, coefficients);
        scene.addComponent(probeEntity, probe);

        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.fromJson(serializer.toJson(scene));
        IrradianceProbe restored = loaded.getComponent(loaded.getEntity(1), IrradianceProbe.class);
        assertEquals(probe, restored);
        assertTrue(Arrays.equals(coefficients, restored.coefficients()));
        assertEquals(serializer.toJson(scene), serializer.toJson(loaded));
    }

    @Test
    void spriteAndTextRenderersRoundTrip() throws Exception {
        Scene scene = new Scene("2D Renderers");
        Entity entity = scene.createEntity("Overlay");
        scene.addComponent(entity, new Transform());
        SpriteRenderer sprite = new SpriteRenderer("textures/ui.png", 64.0f, true, false, 2);
        TextRenderer text = new TextRenderer("Școala înțeleaptă", 0.4f,
                new Vec3(0.8f, 0.9f, 1.0f), true, true, 3);
        scene.addComponent(entity, sprite);
        scene.addComponent(entity, text);

        SceneSerializer serializer = new SceneSerializer();
        Scene loaded = serializer.fromJson(serializer.toJson(scene));
        Entity restored = loaded.getEntity(1);
        assertEquals(sprite, loaded.getComponent(restored, SpriteRenderer.class));
        assertEquals(text, loaded.getComponent(restored, TextRenderer.class));
        assertEquals(serializer.toJson(scene), serializer.toJson(loaded));
    }

    @Test
    void renderComponentsRejectInvalidScaleAndColour() {
        assertThrows(IllegalArgumentException.class,
                () -> new SpriteRenderer("textures/ui.png", 0.0f, false, true, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new TextRenderer("Hello", 0.25f, new Vec3(-1, 1, 1), false, true, 0));
    }

    @Test
    void unbakedProbeCanBeAuthoredButRequiresTransform() throws Exception {
        Scene scene = new SceneSerializer().fromJson("""
                {"format":"engine-scene","formatVersion":1,"name":"Unbaked","entities":[
                  {"id":1,"name":"Probe","components":{
                    "Transform":{"position":[0,0,0]},
                    "IrradianceProbe":{"influenceRadius":2.5}
                  }}
                ]}
                """);
        IrradianceProbe probe = scene.getComponent(scene.getEntity(1), IrradianceProbe.class);
        assertFalse(probe.isBaked());
        assertTrue(new SceneSerializer().toJson(scene).contains("\"influenceRadius\""));

        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format":"engine-scene","formatVersion":1,"name":"Invalid","entities":[
                          {"id":1,"name":"Probe","components":{"IrradianceProbe":{}}}
                        ]}
                        """));
        assertTrue(error.getMessage().contains("requires a Transform"), error.getMessage());
    }

    @Test
    void invalidProbeCoefficientCountIsRejected() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format":"engine-scene","formatVersion":1,"name":"Invalid","entities":[
                          {"id":1,"name":"Probe","components":{
                            "Transform":{},
                            "IrradianceProbe":{"coefficients":[1,2]}
                          }}
                        ]}
                        """));
        assertTrue(error.getMessage().contains("27 numbers"), error.getMessage());
    }

    @Test
    void missingOptionalFieldsTakeDefaults() throws Exception {
        Scene scene = new SceneSerializer().fromJson("""
                {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                  {"id": 1, "name": "Bare", "components": {
                    "Transform": {},
                    "MeshRenderer": {"mesh": "primitive:triangle"}
                  }}
                ]}
                """);
        Entity entity = scene.getEntity(1);
        Transform transform = scene.getComponent(entity, Transform.class);
        assertEquals(Vec3.ZERO, transform.position());
        assertEquals(Vec3.ZERO, transform.rotationEulerDegrees());
        assertEquals(Vec3.ONE, transform.scale());
        MeshRenderer meshRenderer = scene.getComponent(entity, MeshRenderer.class);
        assertEquals("material:white", meshRenderer.materialAssetId());
        assertTrue(meshRenderer.visible());
        assertEquals(0, meshRenderer.layer());
    }

    @Test
    void loadFailureLeavesThePreviousSceneUntouched() throws Exception {
        SceneSerializer serializer = new SceneSerializer();
        Scene good = serializer.load(Paths.get("assets", "scenes", "triangle.scene.json"));
        assertThrows(SceneLoadException.class, () ->
                serializer.fromJson("""
                        {"format": "engine-scene", "formatVersion": 1, "name": "X", "entities": [
                          {"id": 1, "name": "A", "components": {}},
                          {"id": 1, "name": "B", "components": {}}
                        ]}
                        """));
        assertEquals(1, good.entityCount());
        assertEquals("Triangle", good.nameOf(good.getEntity(1)));
    }

    @Test
    void editorBlockIsPreservedVerbatim() throws Exception {
        Scene scene = new SceneSerializer().fromJson("""
                {"format": "engine-scene", "formatVersion": 1, "name": "X",
                 "editor": {"camera": [0, 1.2, 4], "selected": 1},
                 "entities": []}
                """);
        assertEquals("[0,1.2,4]", scene.editorBlock().get("camera").toString());
        String saved = new SceneSerializer().toJson(scene);
        assertEquals(scene.editorBlock(), MAPPER.readTree(saved).get("editor"));
    }

    private Scene buildScene() throws Exception {
        Scene scene = new Scene("Round Trip");
        Entity a = scene.createEntity("Triangle_A");
        scene.addComponent(a, new Transform(new Vec3(1, 2, 3), new Vec3(0, 90, 0), new Vec3(2, 2, 2)));
        scene.addComponent(a, new MeshRenderer("primitive:triangle", "material:white", true, 0));
        Entity b = scene.createEntity("Triangle_B");
        scene.addComponent(b, new Transform(new Vec3(0.6f, 0, 0), Vec3.ZERO, Vec3.ONE));
        scene.addComponent(b, new Parent(1));
        scene.addUnknownComponent(b, "Experimental", MAPPER.readTree("{\"custom\": [1, 2]}"));
        scene.setEditorBlock(MAPPER.readTree("{\"grid\": true}"));
        return scene;
    }
}

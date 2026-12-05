package scene;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit layer: light/fog scene data, round-trips and load-time light-budget enforcement. */
@Tag("unit")
class LightSerializerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void lightsAndFogRoundTripAsKnownSceneData() throws Exception {
        String json = """
                {
                  "format":"engine-scene","formatVersion":1,"name":"Lighting",
                  "fog":{"density":0.02,"heightFalloff":0.1,"baseHeight":0.5,"colour":[0.5,0.6,0.7]},
                  "entities":[
                    {"id":1,"name":"Sun","components":{"Light":{
                      "type":"DIRECTIONAL","colour":[1,0.9,0.8],"intensity":3,"castShadow":true
                    }}},
                    {"id":2,"name":"Fill","components":{"Light":{
                      "type":"POINT","colour":[0.2,0.3,1],"intensity":2,"range":8
                    }}}
                  ]
                }
                """;

        SceneSerializer serializer = new SceneSerializer();
        Scene scene = serializer.fromJson(json);

        assertEquals(new Fog(0.02f, 0.1f, 0.5f, new Vec3(0.5f, 0.6f, 0.7f)), scene.fog());
        Light sun = scene.getComponent(scene.getEntity(1), Light.class);
        Light fill = scene.getComponent(scene.getEntity(2), Light.class);
        assertEquals(Light.Type.DIRECTIONAL, sun.type());
        assertEquals(3.0f, sun.intensity(), 1e-6f);
        assertTrue(sun.castShadow());
        assertFalse(fill.castShadow());
        assertFalse(scene.unknownComponents(scene.getEntity(1)).containsKey("Light"));

        JsonNode saved = MAPPER.readTree(serializer.toJson(scene));
        assertEquals("DIRECTIONAL", saved.get("entities").get(0)
                .get("components").get("Light").get("type").asText());
        assertEquals(0.02, saved.get("fog").get("density").asDouble(), 1e-6);
    }

    @Test
    void sceneRejectsMoreThanSixteenLightsWithNames() {
        List<String> entities = new ArrayList<>();
        for (int i = 1; i <= 17; i++) {
            entities.add("{\"id\":" + i + ",\"name\":\"Light_" + i
                    + "\",\"components\":{\"Light\":{\"type\":\"POINT\"}}}");
        }

        SceneLoadException error = assertThrows(SceneLoadException.class,
                () -> loadScene(String.join(",", entities)));

        assertTrue(error.getMessage().contains("17 lights"));
        assertTrue(error.getMessage().contains("maximum is 16"));
        assertTrue(error.getMessage().contains("Light_17"));
    }

    @Test
    void sceneRejectsMoreThanOneShadowedDirectionalLight() {
        String entities = """
                {"id":1,"name":"Sun A","components":{"Light":{"type":"DIRECTIONAL","castShadow":true}}},
                {"id":2,"name":"Sun B","components":{"Light":{"type":"DIRECTIONAL","castShadow":true}}}
                """;

        SceneLoadException error = assertThrows(SceneLoadException.class, () -> loadScene(entities));

        assertTrue(error.getMessage().contains("shadowed directional"));
        assertTrue(error.getMessage().contains("Sun A"));
        assertTrue(error.getMessage().contains("Sun B"));
    }

    @Test
    void sceneRejectsMoreThanFourShadowedSpotLights() {
        List<String> entities = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            entities.add("{\"id\":" + i + ",\"name\":\"Spot_" + i
                    + "\",\"components\":{\"Light\":{\"type\":\"SPOT\",\"castShadow\":true}}}");
        }

        SceneLoadException error = assertThrows(SceneLoadException.class,
                () -> loadScene(String.join(",", entities)));

        assertTrue(error.getMessage().contains("shadowed spot"));
        assertTrue(error.getMessage().contains("Spot_5"));
    }

    @Test
    void pointLightCannotRequestUnsupportedShadowing() {
        SceneLoadException error = assertThrows(SceneLoadException.class, () ->
                loadScene("""
                        {"id":1,"name":"Point","components":{
                          "Light":{"type":"POINT","castShadow":true}
                        }}
                        """));

        assertTrue(error.getMessage().contains("Point lights do not cast shadows"));
    }

    @Test
    void invalidFogAndLightValuesAreRejectedAtLoad() {
        SceneLoadException fogError = assertThrows(SceneLoadException.class, () ->
                new SceneSerializer().fromJson("""
                        {"format":"engine-scene","formatVersion":1,"name":"Bad Fog",
                         "fog":{"density":-1},"entities":[]}
                        """));
        SceneLoadException lightError = assertThrows(SceneLoadException.class, () ->
                loadScene("""
                        {"id":1,"name":"Bad Spot","components":{
                          "Light":{"type":"SPOT","innerConeDegrees":60,"outerConeDegrees":30}
                        }}
                        """));

        assertTrue(fogError.getMessage().contains("density"));
        assertTrue(lightError.getMessage().contains("cone angles"));
    }

    private static Scene loadScene(String entities) throws SceneLoadException {
        return new SceneSerializer().fromJson("""
                {"format":"engine-scene","formatVersion":1,"name":"Budget","entities":[%s]}
                """.formatted(entities));
    }
}

package scene;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.JsonGeneratorDelegate;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import audio.AudioBus;
import audio.AudioSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Reads and writes {@code .scene.json} files (Chapter 02 §2.4).
 * One scene is one file, JSON (the Phase 0 library, Jackson —
 * ADR 0002), UTF-8, with a header:
 *
 * <pre>
 * {
 *   "format": "engine-scene",
 *   "formatVersion": 1,
 *   "name": "Triangle",
 *   "entities": [ ... ]
 * }
 * </pre>
 *
 * <p>Rules, all enforced here and documented in
 * {@code docs/scene-format.md}:</p>
 * <ul>
 *   <li>{@code formatVersion} is mandatory; a missing or newer
 *       version is rejected with a clear error naming the version
 *       found and the version supported — never silently loaded.</li>
 *   <li>Load is atomic: the file is parsed fully and validated
 *       fully, and only then is the {@link Scene} built. If
 *       validation fails at entity 47 of 50, the caller still has
 *       no scene — it has an exception, and any previous scene is
 *       untouched.</li>
 *   <li>Unknown component types are preserved on load and re-saved
 *       verbatim (forward compatibility) and logged at WARN naming
 *       the component. Unknown fields inside a known component are
 *       ignored with a WARN, not an error.</li>
 *   <li>Missing optional fields take documented defaults
 *       ({@code visible} defaults {@code true}, {@code scale}
 *       defaults {@code [1,1,1]}, {@code layer} defaults
 *       {@code 0}).</li>
 *   <li>A {@code Parent.parentId} that does not exist is an error
 *       naming the entity; duplicate entity ids or duplicate names
 *       are errors; a parent cycle is an error; a zero scale on any
 *       axis is an error. (The plan disagrees with itself on zero
 *       scale — §2.3.3 says WARN-and-clamp, §2.6 test 4 says
 *       reject — and this code follows the test list; see ADR
 *       0004.)</li>
 *   <li>Save is atomic too: it writes to a temporary file in the
 *       same directory and renames it over the target, so a crash
 *       mid-save never leaves a truncated scene.</li>
 *   <li>Save output is deterministic: entities sorted by id,
 *       components sorted by name, numbers at a fixed precision of
 *       6 decimal places — so a save with no changes produces no
 *       diff in version control, and the editor's dirty check is a
 *       string comparison.</li>
 * </ul>
 */
public final class SceneSerializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(SceneSerializer.class);

    /** The only scene format version this build understands. */
    public static final int SUPPORTED_FORMAT_VERSION = 1;

    private static final String FORMAT = "engine-scene";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Loads a scene from a file. Throws, never returns a
     * half-loaded scene.
     */
    public Scene load(Path file) throws SceneLoadException {
        final String json;
        try {
            json = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SceneLoadException("Cannot read scene file " + file + ": " + e.getMessage(), file);
        }
        try {
            return fromJson(json);
        } catch (SceneLoadException e) {
            throw new SceneLoadException(e.getMessage(), file, e.lineHint());
        }
    }

    /** Parses a scene from its JSON text. Throws, never returns a half-loaded scene. */
    public Scene fromJson(String json) throws SceneLoadException {
        final JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (IOException e) {
            throw new SceneLoadException("Scene is not valid JSON: " + e.getMessage(), null);
        }
        if (root == null || !root.isObject()) {
            throw new SceneLoadException("Scene must be a JSON object", null);
        }
        ObjectNode rootObject = (ObjectNode) root;

        JsonNode versionNode = rootObject.get("formatVersion");
        if (versionNode == null || versionNode.isNull()) {
            throw new SceneLoadException(
                    "Scene has no formatVersion (supported version: " + SUPPORTED_FORMAT_VERSION + ")", null);
        }
        if (!versionNode.isIntegralNumber()) {
            throw new SceneLoadException(
                    "Scene formatVersion must be an integer, found: " + versionNode, null);
        }
        int formatVersion = versionNode.intValue();
        if (formatVersion != SUPPORTED_FORMAT_VERSION) {
            throw new SceneLoadException("Scene formatVersion " + formatVersion
                    + " is not supported (supported version: " + SUPPORTED_FORMAT_VERSION + ")", null);
        }

        JsonNode formatNode = rootObject.get("format");
        if (formatNode != null && !formatNode.isNull()
                && (!formatNode.isTextual() || !FORMAT.equals(formatNode.asText()))) {
            throw new SceneLoadException(
                    "Scene format must be \"" + FORMAT + "\", found: " + formatNode, null);
        }

        JsonNode nameNode = rootObject.get("name");
        if (nameNode == null || !nameNode.isTextual() || nameNode.asText().isBlank()) {
            throw new SceneLoadException("Scene needs a non-blank \"name\"", null);
        }
        String sceneName = nameNode.asText();

        // Unknown top-level fields are ignored with a WARN — the file
        // may carry data from a later phase (the "editor" block is
        // the known case and is preserved, not ignored).
        for (Iterator<String> it = rootObject.fieldNames(); it.hasNext(); ) {
            String field = it.next();
            if (!field.equals("format") && !field.equals("formatVersion") && !field.equals("name")
                    && !field.equals("entities") && !field.equals("editor") && !field.equals("fog")
                    && !field.equals("audio")) {
                LOGGER.warn("Ignoring unknown top-level field '{}' in scene '{}'", field, sceneName);
            }
        }

        Fog fog = rootObject.has("fog") && !rootObject.get("fog").isNull()
                ? parseFog(rootObject.get("fog"), sceneName) : null;
        String reverbPreset = parseAudioBlock(rootObject, sceneName);
        JsonNode entitiesNode = rootObject.get("entities");
        if (entitiesNode != null && !entitiesNode.isArray()) {
            throw new SceneLoadException("Scene \"entities\" must be an array", null);
        }

        // Parse everything into plain data first; only build the
        // Scene once the whole file has validated.
        List<ParsedEntity> parsed = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();
        Set<String> seenNames = new HashSet<>();
        if (entitiesNode != null) {
            for (JsonNode entityNode : entitiesNode) {
                parsed.add(parseEntity(entityNode, seenIds, seenNames));
            }
        }
        validateParents(parsed);
        validateCameras(parsed);
        validateLightBudget(parsed);
        validateIrradianceProbes(parsed);

        Scene scene = new Scene(sceneName);
        scene.setEditorBlock(rootObject.get("editor"));
        scene.setFog(fog);
        scene.setAudioReverbPreset(reverbPreset);
        buildEntities(scene, parsed);
        return scene;
    }

    /** Builds the parsed entities into a scene (shared by load and subtree restore). */
    private void buildEntities(Scene scene, List<ParsedEntity> parsed) {
        for (ParsedEntity parsedEntity : parsed) {
            Entity entity = scene.createEntityWithId(parsedEntity.id, parsedEntity.name);
            if (parsedEntity.transform != null) {
                scene.addComponent(entity, parsedEntity.transform);
            }
            if (parsedEntity.meshRenderer != null) {
                scene.addComponent(entity, parsedEntity.meshRenderer);
            }
            if (parsedEntity.camera != null) {
                scene.addComponent(entity, parsedEntity.camera);
            }
            if (parsedEntity.light != null) {
                scene.addComponent(entity, parsedEntity.light);
            }
            if (parsedEntity.parent != null) {
                scene.addComponent(entity, parsedEntity.parent);
            }
            if (parsedEntity.irradianceProbe != null) {
                scene.addComponent(entity, parsedEntity.irradianceProbe);
            }
            if (parsedEntity.spriteRenderer != null) {
                scene.addComponent(entity, parsedEntity.spriteRenderer);
            }
            if (parsedEntity.textRenderer != null) {
                scene.addComponent(entity, parsedEntity.textRenderer);
            }
            if (parsedEntity.audioSource != null) {
                scene.addComponent(entity, parsedEntity.audioSource);
            }
            if (parsedEntity.tags != null) {
                scene.addComponent(entity, parsedEntity.tags);
            }
            for (Map.Entry<String, JsonNode> unknown : parsedEntity.unknownComponents.entrySet()) {
                scene.addUnknownComponent(entity, unknown.getKey(), unknown.getValue());
            }
        }
    }

    /**
     * Serialises one entity and its whole subtree (children,
     * grandchildren, …) to a JSON array of entity nodes, in the
     * same shape as the {@code "entities"} array of a scene file.
     * The editor's delete command stores this, so undo restores
     * the deleted entities exactly — same ids, same names, same
     * components, same unknown data (Chapter 04 §4.5).
     */
    public String entityToJson(Scene scene, Entity entity) {
        List<Entity> subtree = new ArrayList<>();
        collectSubtree(scene, entity, subtree);
        subtree.sort((a, b) -> Long.compare(a.id, b.id));
        ArrayNode array = MAPPER.createArrayNode();
        for (Entity member : subtree) {
            array.add(entityNode(scene, member));
        }
        try {
            return MAPPER.writeValueAsString(array);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to serialise entity '" + scene.nameOf(entity) + "'", e);
        }
    }

    /**
     * Restores entities serialised by {@link #entityToJson} into
     * a scene, with their original ids and names, and returns the
     * restored entities in id order. The snapshot must not collide
     * with entities already in the scene (duplicate id or name),
     * every parent must be inside the snapshot or already in the
     * scene, and the restore must not create a parent cycle, a
     * second main camera, or a light budget overflow — the same
     * invariants a scene file load enforces, checked against the
     * scene as it stands.
     */
    public List<Entity> restoreEntities(Scene scene, String json) throws SceneLoadException {
        final JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (IOException e) {
            throw new SceneLoadException("Entity snapshot is not valid JSON: " + e.getMessage(), null);
        }
        if (root == null || !root.isArray()) {
            throw new SceneLoadException("Entity snapshot must be a JSON array of entities", null);
        }
        Set<Long> seenIds = new HashSet<>();
        Set<String> seenNames = new HashSet<>();
        for (Entity existing : scene.entities()) {
            seenIds.add(existing.id);
            seenNames.add(scene.nameOf(existing));
        }
        List<ParsedEntity> parsed = new ArrayList<>();
        for (JsonNode entityNode : root) {
            parsed.add(parseEntity(entityNode, seenIds, seenNames));
        }
        Set<Long> parsedIds = new HashSet<>();
        for (ParsedEntity entity : parsed) {
            parsedIds.add(entity.id);
        }
        for (ParsedEntity entity : parsed) {
            if (entity.parent != null) {
                long parentId = entity.parent.parentEntityId();
                if (!parsedIds.contains(parentId) && scene.getEntity(parentId) == null) {
                    throw new SceneLoadException("Entity '" + entity.name + "' (id " + entity.id
                            + "): parent entity " + parentId + " does not exist", null);
                }
            }
        }
        // A cycle inside the snapshot: walk each entity's parents
        // and fail if an entity is its own ancestor.
        for (ParsedEntity entity : parsed) {
            Set<Long> ancestors = new HashSet<>();
            long currentId = entity.id;
            while (true) {
                ParsedEntity current = null;
                for (ParsedEntity candidate : parsed) {
                    if (candidate.id == currentId) {
                        current = candidate;
                        break;
                    }
                }
                if (current == null || current.parent == null) {
                    break;
                }
                long parentId = current.parent.parentEntityId();
                if (!ancestors.add(parentId)) {
                    throw new SceneLoadException("Entity '" + entity.name + "' (id " + entity.id
                            + "): parent cycle involving entity " + parentId, null);
                }
                if (parsedIds.contains(parentId)) {
                    currentId = parentId;
                } else {
                    break;
                }
            }
        }
        for (ParsedEntity entity : parsed) {
            if (entity.camera != null && entity.camera.isMain()) {
                for (Entity existing : scene.entitiesWith(Camera.class)) {
                    Camera existingCamera = scene.getComponent(existing, Camera.class);
                    if (existingCamera != null && existingCamera.isMain()) {
                        throw new SceneLoadException("Entity '" + entity.name + "' (id " + entity.id
                                + "): the scene already has a main camera", null);
                    }
                }
            }
        }
        int lights = scene.entitiesWith(Light.class).size();
        for (ParsedEntity entity : parsed) {
            if (entity.light != null) {
                lights++;
            }
        }
        if (lights > Light.MAX_LIGHTS) {
            throw new SceneLoadException("Restoring these entities would exceed the light budget of "
                    + Light.MAX_LIGHTS + " lights", null);
        }
        buildEntities(scene, parsed);
        List<Entity> restored = new ArrayList<>();
        for (ParsedEntity entity : parsed) {
            restored.add(scene.getEntity(entity.id));
        }
        restored.sort((a, b) -> Long.compare(a.id, b.id));
        return restored;
    }

    private void collectSubtree(Scene scene, Entity entity, List<Entity> out) {
        out.add(entity);
        for (Entity child : scene.childrenOf(entity)) {
            collectSubtree(scene, child, out);
        }
    }

    /** One entity as a JSON node, in the scene file's shape (shared by save and snapshot). */
    private ObjectNode entityNode(Scene scene, Entity entity) {
        ObjectNode entityNode = MAPPER.createObjectNode();
        entityNode.put("id", entity.id);
        entityNode.put("name", scene.nameOf(entity));
        Map<String, JsonNode> components = new TreeMap<>();
        Transform transform = scene.getComponent(entity, Transform.class);
        if (transform != null) {
            components.put("Transform", transformNode(transform, entity));
        }
        MeshRenderer meshRenderer = scene.getComponent(entity, MeshRenderer.class);
        if (meshRenderer != null) {
            components.put("MeshRenderer", meshRendererNode(meshRenderer));
        }
        Camera camera = scene.getComponent(entity, Camera.class);
        if (camera != null) {
            components.put("Camera", cameraNode(camera));
        }
        Light light = scene.getComponent(entity, Light.class);
        if (light != null) {
            components.put("Light", lightNode(light));
        }
        Parent parent = scene.getComponent(entity, Parent.class);
        if (parent != null) {
            ObjectNode parentNode = MAPPER.createObjectNode();
            parentNode.put("parentId", parent.parentEntityId());
            components.put("Parent", parentNode);
        }
        IrradianceProbe probe = scene.getComponent(entity, IrradianceProbe.class);
        if (probe != null) {
            components.put("IrradianceProbe", irradianceProbeNode(probe));
        }
        SpriteRenderer spriteRenderer = scene.getComponent(entity, SpriteRenderer.class);
        if (spriteRenderer != null) {
            components.put("SpriteRenderer", spriteRendererNode(spriteRenderer));
        }
        TextRenderer textRenderer = scene.getComponent(entity, TextRenderer.class);
        if (textRenderer != null) {
            components.put("TextRenderer", textRendererNode(textRenderer));
        }
        AudioSource audioSource = scene.getComponent(entity, AudioSource.class);
        if (audioSource != null) {
            components.put("AudioSource", audioSourceNode(audioSource));
        }
        Tags tags = scene.getComponent(entity, Tags.class);
        if (tags != null) {
            components.put("Tags", tagsNode(tags));
        }
        for (Map.Entry<String, JsonNode> unknown : scene.unknownComponents(entity).entrySet()) {
            components.put(unknown.getKey(), unknown.getValue());
        }
        ObjectNode componentsNode = entityNode.putObject("components");
        for (Map.Entry<String, JsonNode> component : components.entrySet()) {
            componentsNode.set(component.getKey(), component.getValue());
        }
        return entityNode;
    }

    /**
     * Serialises a scene to its canonical JSON text: entities sorted
     * by id, components sorted by name, numbers at 6 decimal places.
     * Saving this text and loading it back produces byte-identical
     * output.
     */
    public String toJson(Scene scene) {
        ObjectNode root = MAPPER.createObjectNode();
        root.put("format", FORMAT);
        root.put("formatVersion", SUPPORTED_FORMAT_VERSION);
        root.put("name", scene.name());
        if (scene.fog() != null) {
            root.set("fog", fogNode(scene.fog()));
        }
        if (!"none".equalsIgnoreCase(scene.audioReverbPreset())) {
            ObjectNode audio = MAPPER.createObjectNode();
            audio.put("reverbPreset", scene.audioReverbPreset());
            root.set("audio", audio);
        }
        ArrayNode entities = root.putArray("entities");
        for (Entity entity : scene.entities()) {
            entities.add(entityNode(scene, entity));
        }
        if (scene.editorBlock() != null) {
            root.set("editor", scene.editorBlock());
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             JsonGenerator generator = new FixedPrecisionGenerator(MAPPER.getFactory().createGenerator(out))) {
            generator.setPrettyPrinter(new DefaultPrettyPrinter()
                    .withObjectIndenter(new DefaultIndenter("  ", "\n")));
            // Write through the mapper, not generator.writeTree():
            // the delegate's writeTree hands the whole tree to the
            // inner generator, bypassing the fixed-precision overrides
            // below, while the mapper's serialiser calls writeNumber
            // on this generator for every value.
            MAPPER.writeValue(generator, root);
            generator.flush();
            return out.toString(StandardCharsets.UTF_8) + "\n";
        } catch (IOException e) {
            throw new IllegalStateException("Failed to serialise scene '" + scene.name() + "'", e);
        }
    }

    /**
     * Saves a scene atomically: writes to a temporary file in the
     * same directory, then renames it over the target, so a crash
     * mid-save never leaves a truncated scene.
     */
    public void save(Scene scene, Path file) throws IOException {
        Path directory = file.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temp = directory.resolve(file.getFileName().toString() + ".tmp");
        Files.writeString(temp, toJson(scene), StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** One entity, parsed and validated, waiting to be built into a {@link Scene}. */
    private static final class ParsedEntity {
        private final long id;
        private final String name;
        private final Transform transform;
        private final MeshRenderer meshRenderer;
        private final Camera camera;
        private final Light light;
        private final Parent parent;
        private final IrradianceProbe irradianceProbe;
        private final SpriteRenderer spriteRenderer;
        private final TextRenderer textRenderer;
        private final AudioSource audioSource;
        private final Tags tags;
        private final Map<String, JsonNode> unknownComponents;

        private ParsedEntity(long id, String name, Transform transform, MeshRenderer meshRenderer,
                             Camera camera, Light light, Parent parent, IrradianceProbe irradianceProbe,
                             SpriteRenderer spriteRenderer, TextRenderer textRenderer,
                             AudioSource audioSource, Tags tags, Map<String, JsonNode> unknownComponents) {
            this.id = id;
            this.name = name;
            this.transform = transform;
            this.meshRenderer = meshRenderer;
            this.camera = camera;
            this.light = light;
            this.parent = parent;
            this.irradianceProbe = irradianceProbe;
            this.spriteRenderer = spriteRenderer;
            this.textRenderer = textRenderer;
            this.audioSource = audioSource;
            this.tags = tags;
            this.unknownComponents = unknownComponents;
        }
    }

    private ParsedEntity parseEntity(JsonNode node, Set<Long> seenIds, Set<String> seenNames)
            throws SceneLoadException {
        if (!node.isObject()) {
            throw new SceneLoadException("Each scene entity must be a JSON object, found: " + node, null);
        }
        JsonNode idNode = node.get("id");
        if (idNode == null || !idNode.isIntegralNumber()) {
            throw new SceneLoadException("Each scene entity needs an integer \"id\"", null);
        }
        long id = idNode.longValue();
        if (!seenIds.add(id)) {
            throw new SceneLoadException("Duplicate entity id " + id + " in scene", null);
        }
        JsonNode nameNode = node.get("name");
        if (nameNode == null || !nameNode.isTextual() || nameNode.asText().isBlank()) {
            throw new SceneLoadException("Entity with id " + id + " needs a non-blank \"name\"", null);
        }
        String name = nameNode.asText();
        if (!seenNames.add(name)) {
            throw new SceneLoadException("Duplicate entity name '" + name + "' in scene", null);
        }
        for (Iterator<String> it = node.fieldNames(); it.hasNext(); ) {
            String field = it.next();
            if (!field.equals("id") && !field.equals("name") && !field.equals("components")) {
                LOGGER.warn("Ignoring unknown field '{}' on entity '{}' (id {})", field, name, id);
            }
        }

        Transform transform = null;
        MeshRenderer meshRenderer = null;
        Camera camera = null;
        Light light = null;
        Parent parent = null;
        IrradianceProbe irradianceProbe = null;
        SpriteRenderer spriteRenderer = null;
        TextRenderer textRenderer = null;
        AudioSource audioSource = null;
        Tags tags = null;
        Map<String, JsonNode> unknownComponents = new LinkedHashMap<>();
        JsonNode componentsNode = node.get("components");
        if (componentsNode != null && !componentsNode.isNull()) {
            if (!componentsNode.isObject()) {
                throw new SceneLoadException(
                        "Entity '" + name + "' (id " + id + "): \"components\" must be an object", null);
            }
            for (Iterator<Map.Entry<String, JsonNode>> it = componentsNode.fields(); it.hasNext(); ) {
                Map.Entry<String, JsonNode> entry = it.next();
                String type = entry.getKey();
                JsonNode data = entry.getValue();
                switch (type) {
                    case "Transform" -> transform = parseTransform(data, name, id);
                    case "MeshRenderer" -> meshRenderer = parseMeshRenderer(data, name, id);
                    case "Camera" -> camera = parseCamera(data, name, id);
                    case "Light" -> light = parseLight(data, name, id);
                    case "Parent" -> parent = parseParent(data, name, id);
                    case "IrradianceProbe" -> irradianceProbe = parseIrradianceProbe(data, name, id);
                    case "SpriteRenderer" -> spriteRenderer = parseSpriteRenderer(data, name, id);
                    case "TextRenderer" -> textRenderer = parseTextRenderer(data, name, id);
                    case "AudioSource" -> audioSource = parseAudioSource(data, name, id);
                    case "Tags" -> tags = parseTags(data, name, id);
                    case "Name" -> {
                        // The name lives on the entity itself ("name"
                        // field), not in components; a Name entry in
                        // the file is ignored with a WARN.
                        LOGGER.warn("Ignoring \"Name\" component on entity '{}' (id {}): "
                                + "the name lives on the entity itself", name, id);
                    }
                    default -> {
                        LOGGER.warn("Unknown component '{}' on entity '{}' (id {}): "
                                + "preserving it verbatim", type, name, id);
                        unknownComponents.put(type, data);
                    }
                }
            }
        }
        return new ParsedEntity(id, name, transform, meshRenderer, camera, light, parent,
                irradianceProbe, spriteRenderer, textRenderer, audioSource, tags, unknownComponents);
    }

    private SpriteRenderer parseSpriteRenderer(JsonNode data, String entityName, long entityId)
            throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"SpriteRenderer\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "SpriteRenderer",
                Set.of("texture", "pixelsPerUnit", "billboard", "visible", "layer"));
        String texture = stringField(data, "texture", "", entityName, entityId, "SpriteRenderer");
        float pixelsPerUnit = floatField(data, "pixelsPerUnit", 100.0f,
                entityName, entityId, "SpriteRenderer");
        boolean billboard = booleanField(data, "billboard", false, entityName, entityId, "SpriteRenderer");
        boolean visible = booleanField(data, "visible", true, entityName, entityId, "SpriteRenderer");
        int layer = intField(data, "layer", 0, entityName, entityId, "SpriteRenderer");
        try {
            return new SpriteRenderer(texture, pixelsPerUnit, billboard, visible, layer);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): invalid SpriteRenderer: " + e.getMessage(), null);
        }
    }

    private TextRenderer parseTextRenderer(JsonNode data, String entityName, long entityId)
            throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"TextRenderer\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "TextRenderer",
                Set.of("text", "worldHeight", "colour", "billboard", "visible", "layer"));
        String text = stringField(data, "text", "", entityName, entityId, "TextRenderer");
        float worldHeight = floatField(data, "worldHeight", 0.25f,
                entityName, entityId, "TextRenderer");
        Vec3 colour = vec3Field(data, "colour", Vec3.ONE, entityName, entityId, "TextRenderer");
        boolean billboard = booleanField(data, "billboard", false, entityName, entityId, "TextRenderer");
        boolean visible = booleanField(data, "visible", true, entityName, entityId, "TextRenderer");
        int layer = intField(data, "layer", 0, entityName, entityId, "TextRenderer");
        try {
            return new TextRenderer(text, worldHeight, colour, billboard, visible, layer);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): invalid TextRenderer: " + e.getMessage(), null);
        }
    }

    private AudioSource parseAudioSource(JsonNode data, String entityName, long entityId)
            throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"AudioSource\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "AudioSource",
                Set.of("clip", "volume", "pitch", "loop", "spatial", "playOnAwake",
                        "minDistance", "maxDistance", "rolloff", "bus", "occlusion"));
        String clip = stringField(data, "clip", "", entityName, entityId, "AudioSource");
        float volume = floatField(data, "volume", 1.0f, entityName, entityId, "AudioSource");
        float pitch = floatField(data, "pitch", 1.0f, entityName, entityId, "AudioSource");
        boolean loop = booleanField(data, "loop", false, entityName, entityId, "AudioSource");
        boolean spatial = booleanField(data, "spatial", true, entityName, entityId, "AudioSource");
        boolean playOnAwake = booleanField(data, "playOnAwake", false,
                entityName, entityId, "AudioSource");
        float minDistance = floatField(data, "minDistance", 1.0f, entityName, entityId, "AudioSource");
        float maxDistance = floatField(data, "maxDistance", 30.0f, entityName, entityId, "AudioSource");
        float rolloff = floatField(data, "rolloff", 1.0f, entityName, entityId, "AudioSource");
        String busName = stringField(data, "bus", "SFX", entityName, entityId, "AudioSource");
        float occlusion = floatField(data, "occlusion", 0.0f, entityName, entityId, "AudioSource");
        AudioBus bus;
        try {
            bus = AudioBus.valueOf(busName.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): unknown audio bus '" + busName + "'", null);
        }
        try {
            return new AudioSource(clip, volume, pitch, loop, spatial, playOnAwake,
                    minDistance, maxDistance, rolloff, bus, occlusion);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): invalid AudioSource: " + e.getMessage(), null);
        }
    }

    private Tags parseTags(JsonNode data, String entityName, long entityId)
            throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"Tags\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "Tags", Set.of("tags"));
        JsonNode tagsNode = data.get("tags");
        if (tagsNode == null || !tagsNode.isArray()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"Tags\" needs a \"tags\" array", null);
        }
        Set<String> tags = new LinkedHashSet<>();
        for (JsonNode tag : tagsNode) {
            if (!tag.isTextual() || tag.asText().isBlank()) {
                throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                        + "): every tag must be a non-blank string", null);
            }
            tags.add(tag.asText());
        }
        try {
            return new Tags(tags);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): invalid Tags: " + e.getMessage(), null);
        }
    }

    /**
     * The top-level {@code "audio"} block: only the reverb
     * preset lives there (Chapter 05 §5.5). An unknown preset
     * is a WARN with a fall back to "none" (see
     * {@link audio.ReverbPreset#fromName}).
     */
    private String parseAudioBlock(ObjectNode rootObject, String sceneName) throws SceneLoadException {
        JsonNode audio = rootObject.get("audio");
        if (audio == null || audio.isNull()) {
            return "none";
        }
        if (!audio.isObject()) {
            throw new SceneLoadException("Scene '" + sceneName + "': \"audio\" must be an object", null);
        }
        for (Iterator<String> it = audio.fieldNames(); it.hasNext(); ) {
            String field = it.next();
            if (!field.equals("reverbPreset")) {
                LOGGER.warn("Ignoring unknown field '{}' in the scene audio block for '{}'",
                        field, sceneName);
            }
        }
        JsonNode preset = audio.get("reverbPreset");
        if (preset == null || preset.isNull()) {
            return "none";
        }
        if (!preset.isTextual()) {
            throw new SceneLoadException(
                    "Scene '" + sceneName + "': \"reverbPreset\" must be a string", null);
        }
        return preset.asText();
    }

    private Fog parseFog(JsonNode data, String sceneName) throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Scene '" + sceneName + "': \"fog\" must be an object", null);
        }
        for (Iterator<String> it = data.fieldNames(); it.hasNext(); ) {
            String field = it.next();
            if (!Set.of("density", "heightFalloff", "baseHeight", "colour").contains(field)) {
                LOGGER.warn("Ignoring unknown field '{}' in fog settings for scene '{}'", field, sceneName);
            }
        }
        float density = floatField(data, "density", 0.0f, sceneName, -1, "fog");
        float heightFalloff = floatField(data, "heightFalloff", 0.1f, sceneName, -1, "fog");
        float baseHeight = floatField(data, "baseHeight", 0.0f, sceneName, -1, "fog");
        Vec3 colour = vec3Field(data, "colour", new Vec3(0.5f, 0.6f, 0.7f),
                sceneName, -1, "fog");
        try {
            return new Fog(density, heightFalloff, baseHeight, colour);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Scene '" + sceneName + "': invalid fog settings: "
                    + e.getMessage(), null);
        }
    }

    private Light parseLight(JsonNode data, String entityName, long entityId) throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"Light\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "Light",
                Set.of("type", "colour", "intensity", "range", "innerConeDegrees",
                        "outerConeDegrees", "castShadow", "shadowMapSize"));
        JsonNode typeNode = data.get("type");
        if (typeNode == null || !typeNode.isTextual()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): Light needs a textual \"type\"", null);
        }
        Light.Type type;
        try {
            type = Light.Type.valueOf(typeNode.asText().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): unknown Light type '" + typeNode.asText()
                    + "' (expected DIRECTIONAL, POINT or SPOT)", null);
        }
        Vec3 colour = vec3Field(data, "colour", Vec3.ONE, entityName, entityId, "Light");
        float intensity = floatField(data, "intensity", Light.DEFAULT_INTENSITY,
                entityName, entityId, "Light");
        float range = floatField(data, "range", Light.DEFAULT_RANGE, entityName, entityId, "Light");
        float innerCone = floatField(data, "innerConeDegrees", Light.DEFAULT_INNER_CONE_DEGREES,
                entityName, entityId, "Light");
        float outerCone = floatField(data, "outerConeDegrees", Light.DEFAULT_OUTER_CONE_DEGREES,
                entityName, entityId, "Light");
        boolean castShadow = booleanField(data, "castShadow", false, entityName, entityId, "Light");
        int shadowMapSize = intField(data, "shadowMapSize", Light.DEFAULT_SHADOW_MAP_SIZE,
                entityName, entityId, "Light");
        try {
            return new Light(type, colour, intensity, range, innerCone, outerCone,
                    castShadow, shadowMapSize);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): invalid Light: " + e.getMessage(), null);
        }
    }

    private Transform parseTransform(JsonNode data, String entityName, long entityId) throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException(
                    "Entity '" + entityName + "' (id " + entityId + "): \"Transform\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "Transform",
                Set.of("position", "rotation", "scale"));
        Vec3 position = vec3Field(data, "position", Vec3.ZERO, entityName, entityId, "Transform");
        Vec3 rotation = vec3Field(data, "rotation", Vec3.ZERO, entityName, entityId, "Transform");
        Vec3 scale = vec3Field(data, "scale", Vec3.ONE, entityName, entityId, "Transform");
        if (scale.x() == 0.0f || scale.y() == 0.0f || scale.z() == 0.0f) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): Transform scale must not be zero on any axis (found " + scale + ")", null);
        }
        return new Transform(position, rotation, scale);
    }

    private MeshRenderer parseMeshRenderer(JsonNode data, String entityName, long entityId)
            throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"MeshRenderer\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "MeshRenderer",
                Set.of("mesh", "material", "visible", "layer"));
        JsonNode meshNode = data.get("mesh");
        if (meshNode == null || !meshNode.isTextual() || meshNode.asText().isBlank()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): MeshRenderer needs a non-blank \"mesh\" asset id", null);
        }
        String material = stringField(data, "material", "material:white", entityName, entityId, "MeshRenderer");
        boolean visible = booleanField(data, "visible", true, entityName, entityId, "MeshRenderer");
        int layer = intField(data, "layer", 0, entityName, entityId, "MeshRenderer");
        return new MeshRenderer(meshNode.asText(), material, visible, layer);
    }

    /**
     * Parses a Camera component (Chapter 03 §3.2.1). A non-positive
     * near plane is clamped to the default with a WARN — the
     * projection matrix is undefined at near &le; 0, and a scene
     * that fails to load over one number is worse than a scene
     * that loads with a warned-about default. The same applies to
     * a far plane not greater than near.
     */
    private Camera parseCamera(JsonNode data, String entityName, long entityId) throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"Camera\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "Camera",
                Set.of("projection", "fovDegrees", "orthoHalfHeight", "near", "far", "isMain", "mode"));
        String projectionText = stringField(data, "projection", "perspective", entityName, entityId, "Camera");
        Camera.Projection projection = switch (projectionText.toLowerCase(Locale.ROOT)) {
            case "perspective" -> Camera.Projection.PERSPECTIVE;
            case "orthographic" -> Camera.Projection.ORTHOGRAPHIC;
            default -> throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): Camera \"projection\" must be \"perspective\" or \"orthographic\", found: "
                    + projectionText, null);
        };
        float fovDegrees = floatField(data, "fovDegrees", Camera.DEFAULT_FOV_DEGREES, entityName, entityId, "Camera");
        float orthoHalfHeight = floatField(data, "orthoHalfHeight", Camera.DEFAULT_ORTHO_HALF_HEIGHT,
                entityName, entityId, "Camera");
        float near = floatField(data, "near", Camera.DEFAULT_NEAR, entityName, entityId, "Camera");
        if (near <= 0) {
            LOGGER.warn("Entity '{}' (id {}): Camera \"near\" must be > 0, clamping {} to {}",
                    entityName, entityId, near, Camera.DEFAULT_NEAR);
            near = Camera.DEFAULT_NEAR;
        }
        float far = floatField(data, "far", Camera.DEFAULT_FAR, entityName, entityId, "Camera");
        if (far <= near) {
            LOGGER.warn("Entity '{}' (id {}): Camera \"far\" must be > near ({}), clamping {} to {}",
                    entityName, entityId, near, far, Camera.DEFAULT_FAR);
            far = Camera.DEFAULT_FAR;
        }
        boolean isMain = booleanField(data, "isMain", false, entityName, entityId, "Camera");
        // The mode is a property of the camera entity (Chapter 15
        // §15.2): a scene file without one is first-person. An
        // unknown mode is a load error, like an unknown
        // projection — the director cannot guess which view the
        // author meant, and a silent default would hide it.
        String modeText = stringField(data, "mode", CameraMode.FIRST_PERSON.id(),
                entityName, entityId, "Camera");
        CameraMode mode;
        try {
            mode = CameraMode.fromId(modeText.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): Camera \"mode\" must be \"first_person\", \"third_person\", \"free\", "
                    + "\"isometric\" or \"top_down\", found: " + modeText, null);
        }
        return new Camera(projection, fovDegrees, orthoHalfHeight, near, far, isMain, mode);
    }

    /** Two main cameras is a load-time error: the loader cannot guess which view the author meant. */
    private void validateCameras(List<ParsedEntity> parsed) throws SceneLoadException {
        List<String> mains = new ArrayList<>();
        for (ParsedEntity entity : parsed) {
            if (entity.camera != null && entity.camera.isMain()) {
                mains.add("'" + entity.name + "' (id " + entity.id + ")");
            }
        }
        if (mains.size() > 1) {
            throw new SceneLoadException("Scene has " + mains.size()
                    + " main cameras (" + String.join(", ", mains) + "); at most one camera may be main", null);
        }
    }

    private void validateLightBudget(List<ParsedEntity> parsed) throws SceneLoadException {
        List<LightBudget.Entry> lights = new ArrayList<>();
        for (ParsedEntity entity : parsed) {
            if (entity.light != null) {
                lights.add(new LightBudget.Entry(entity.name, entity.id, entity.light));
            }
        }
        try {
            LightBudget.validate(lights);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException(e.getMessage(), null);
        }
    }

    private void validateIrradianceProbes(List<ParsedEntity> parsed) throws SceneLoadException {
        int count = 0;
        for (ParsedEntity entity : parsed) {
            if (entity.irradianceProbe == null) {
                continue;
            }
            count++;
            if (entity.transform == null) {
                throw new SceneLoadException("Entity '" + entity.name + "' (id " + entity.id
                        + "): IrradianceProbe requires a Transform", null);
            }
        }
        if (count > IrradianceProbe.MAX_PROBES) {
            throw new SceneLoadException("Scene has " + count + " irradiance probes; maximum is "
                    + IrradianceProbe.MAX_PROBES, null);
        }
    }

    private IrradianceProbe parseIrradianceProbe(JsonNode data, String entityName, long entityId)
            throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): \"IrradianceProbe\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "IrradianceProbe",
                Set.of("influenceRadius", "coefficients"));
        float radius = floatField(data, "influenceRadius", 3.0f, entityName, entityId, "IrradianceProbe");
        JsonNode coefficientsNode = data.get("coefficients");
        float[] coefficients = null;
        if (coefficientsNode != null && !coefficientsNode.isNull()) {
            if (!coefficientsNode.isArray() || coefficientsNode.size() != IrradianceProbe.DATA_SIZE) {
                throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                        + "): IrradianceProbe \"coefficients\" must contain "
                        + IrradianceProbe.DATA_SIZE + " numbers", null);
            }
            coefficients = new float[IrradianceProbe.DATA_SIZE];
            for (int i = 0; i < coefficients.length; i++) {
                JsonNode value = coefficientsNode.get(i);
                if (!value.isNumber() || !Double.isFinite(value.doubleValue())) {
                    throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                            + "): IrradianceProbe coefficient " + i + " must be finite", null);
                }
                coefficients[i] = value.floatValue();
            }
        }
        try {
            return new IrradianceProbe(radius, coefficients);
        } catch (IllegalArgumentException e) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): invalid IrradianceProbe: " + e.getMessage(), null);
        }
    }

    private Parent parseParent(JsonNode data, String entityName, long entityId) throws SceneLoadException {
        if (!data.isObject()) {
            throw new SceneLoadException(
                    "Entity '" + entityName + "' (id " + entityId + "): \"Parent\" must be an object", null);
        }
        warnUnknownFields(data, entityName, entityId, "Parent", Set.of("parentId"));
        JsonNode parentNode = data.get("parentId");
        if (parentNode == null || !parentNode.isIntegralNumber()) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId
                    + "): Parent needs an integer \"parentId\"", null);
        }
        return new Parent(parentNode.longValue());
    }

    /** A dangling parent, or a parent cycle, fails the whole load — before any entity is built. */
    private void validateParents(List<ParsedEntity> parsed) throws SceneLoadException {
        Map<Long, ParsedEntity> byId = new HashMap<>();
        for (ParsedEntity entity : parsed) {
            byId.put(entity.id, entity);
        }
        for (ParsedEntity entity : parsed) {
            if (entity.parent == null) {
                continue;
            }
            long parentId = entity.parent.parentEntityId();
            if (!byId.containsKey(parentId)) {
                throw new SceneLoadException("Entity '" + entity.name + "' (id " + entity.id
                        + ") has a dangling parent: no entity with id " + parentId, null);
            }
            // Follow the parent chain; a repeat means a cycle.
            Set<Long> chain = new HashSet<>();
            chain.add(entity.id);
            long current = parentId;
            while (true) {
                if (!chain.add(current)) {
                    throw new SceneLoadException("Entity '" + entity.name + "' (id " + entity.id
                            + ") is part of a parent cycle", null);
                }
                ParsedEntity currentEntity = byId.get(current);
                if (currentEntity == null || currentEntity.parent == null) {
                    break;
                }
                current = currentEntity.parent.parentEntityId();
            }
        }
    }

    private Vec3 vec3Field(JsonNode data, String field, Vec3 fallback,
                           String entityName, long entityId, String component) throws SceneLoadException {
        JsonNode value = data.get(field);
        if (value == null || value.isNull()) {
            return fallback;
        }
        if (!value.isArray() || value.size() != 3) {
            throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId + "): "
                    + component + " \"" + field + "\" must be an array of 3 numbers", null);
        }
        float[] components = new float[3];
        for (int i = 0; i < 3; i++) {
            JsonNode element = value.get(i);
            if (!element.isNumber()) {
                throw new SceneLoadException("Entity '" + entityName + "' (id " + entityId + "): "
                        + component + " \"" + field + "\" must be an array of 3 numbers", null);
            }
            components[i] = element.floatValue();
        }
        return new Vec3(components[0], components[1], components[2]);
    }

    private String stringField(JsonNode data, String field, String fallback,
                               String entityName, long entityId, String component) {
        JsonNode value = data.get(field);
        if (value == null || value.isNull()) {
            return fallback;
        }
        if (!value.isTextual()) {
            LOGGER.warn("Entity '{}' (id {}): {} \"{}\" should be a string, using default '{}'",
                    entityName, entityId, component, field, fallback);
            return fallback;
        }
        return value.asText();
    }

    private boolean booleanField(JsonNode data, String field, boolean fallback,
                                 String entityName, long entityId, String component) {
        JsonNode value = data.get(field);
        if (value == null || value.isNull()) {
            return fallback;
        }
        if (!value.isBoolean()) {
            LOGGER.warn("Entity '{}' (id {}): {} \"{}\" should be a boolean, using default {}",
                    entityName, entityId, component, field, fallback);
            return fallback;
        }
        return value.asBoolean();
    }

    private int intField(JsonNode data, String field, int fallback,
                         String entityName, long entityId, String component) {
        JsonNode value = data.get(field);
        if (value == null || value.isNull()) {
            return fallback;
        }
        if (!value.isIntegralNumber()) {
            LOGGER.warn("Entity '{}' (id {}): {} \"{}\" should be an integer, using default {}",
                    entityName, entityId, component, field, fallback);
            return fallback;
        }
        return value.intValue();
    }

    private float floatField(JsonNode data, String field, float fallback,
                             String entityName, long entityId, String component) {
        JsonNode value = data.get(field);
        if (value == null || value.isNull()) {
            return fallback;
        }
        if (!value.isNumber()) {
            LOGGER.warn("Entity '{}' (id {}): {} \"{}\" should be a number, using default {}",
                    entityName, entityId, component, field, fallback);
            return fallback;
        }
        return value.floatValue();
    }

    private void warnUnknownFields(JsonNode data, String entityName, long entityId,
                                   String component, Set<String> known) {
        for (Iterator<String> it = data.fieldNames(); it.hasNext(); ) {
            String field = it.next();
            if (!known.contains(field)) {
                LOGGER.warn("Ignoring unknown field '{}' in {} on entity '{}' (id {})",
                        field, component, entityName, entityId);
            }
        }
    }

    private ObjectNode transformNode(Transform transform, Entity entity) {
        ObjectNode node = MAPPER.createObjectNode();
        node.set("position", vec3Node(transform.position()));
        node.set("rotation", vec3Node(transform.rotationEulerDegrees()));
        node.set("scale", vec3Node(transform.scale()));
        return node;
    }

    private ObjectNode meshRendererNode(MeshRenderer meshRenderer) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("mesh", meshRenderer.meshAssetId());
        node.put("material", meshRenderer.materialAssetId());
        node.put("visible", meshRenderer.visible());
        node.put("layer", meshRenderer.layer());
        return node;
    }

    private ObjectNode cameraNode(Camera camera) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("projection", camera.projection() == Camera.Projection.PERSPECTIVE
                ? "perspective" : "orthographic");
        node.put("fovDegrees", camera.fovDegrees());
        node.put("orthoHalfHeight", camera.orthoHalfHeight());
        node.put("near", camera.near());
        node.put("far", camera.far());
        node.put("isMain", camera.isMain());
        node.put("mode", camera.mode().id());
        return node;
    }

    /** Tags as JSON: {@code {"tags": ["roof"]}} — in the order the tags were given. */
    private ObjectNode tagsNode(Tags tags) {
        ObjectNode node = MAPPER.createObjectNode();
        ArrayNode array = node.putArray("tags");
        for (String tag : tags.tags()) {
            array.add(tag);
        }
        return node;
    }

    private ObjectNode lightNode(Light light) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("type", light.type().name());
        node.set("colour", vec3Node(light.colour()));
        node.put("intensity", light.intensity());
        node.put("range", light.range());
        node.put("innerConeDegrees", light.innerConeDegrees());
        node.put("outerConeDegrees", light.outerConeDegrees());
        node.put("castShadow", light.castShadow());
        node.put("shadowMapSize", light.shadowMapSize());
        return node;
    }

    private ObjectNode irradianceProbeNode(IrradianceProbe probe) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("influenceRadius", probe.influenceRadius());
        float[] coefficients = probe.coefficients();
        if (coefficients != null) {
            ArrayNode values = node.putArray("coefficients");
            for (float coefficient : coefficients) {
                values.add(coefficient);
            }
        }
        return node;
    }

    private ObjectNode spriteRendererNode(SpriteRenderer spriteRenderer) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("texture", spriteRenderer.textureAssetId());
        node.put("pixelsPerUnit", spriteRenderer.pixelsPerUnit());
        node.put("billboard", spriteRenderer.billboard());
        node.put("visible", spriteRenderer.visible());
        node.put("layer", spriteRenderer.layer());
        return node;
    }

    private ObjectNode textRendererNode(TextRenderer textRenderer) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("text", textRenderer.text());
        node.put("worldHeight", textRenderer.worldHeight());
        node.set("colour", vec3Node(textRenderer.colour()));
        node.put("billboard", textRenderer.billboard());
        node.put("visible", textRenderer.visible());
        node.put("layer", textRenderer.layer());
        return node;
    }

    private ObjectNode audioSourceNode(AudioSource source) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("clip", source.clipAssetId());
        node.put("volume", source.volume());
        node.put("pitch", source.pitch());
        node.put("loop", source.loop());
        node.put("spatial", source.spatial());
        node.put("playOnAwake", source.playOnAwake());
        node.put("minDistance", source.minDistance());
        node.put("maxDistance", source.maxDistance());
        node.put("rolloff", source.rolloff());
        node.put("bus", source.bus().name());
        node.put("occlusion", source.occlusion());
        return node;
    }

    private ObjectNode fogNode(Fog fog) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("density", fog.density());
        node.put("heightFalloff", fog.heightFalloff());
        node.put("baseHeight", fog.baseHeight());
        node.set("colour", vec3Node(fog.colour()));
        return node;
    }

    private ArrayNode vec3Node(Vec3 value) {
        if (!Float.isFinite(value.x()) || !Float.isFinite(value.y()) || !Float.isFinite(value.z())) {
            throw new IllegalArgumentException("Cannot save a non-finite vector: " + value);
        }
        ArrayNode node = MAPPER.createArrayNode();
        node.add(value.x());
        node.add(value.y());
        node.add(value.z());
        return node;
    }

    /**
     * A generator that writes floating-point numbers at a fixed
     * precision of 6 decimal places, so scene output is
     * deterministic (Chapter 02 §2.4.2). Integers pass through
     * untouched; only doubles and floats are reformatted.
     */
    private static final class FixedPrecisionGenerator extends JsonGeneratorDelegate {
        private FixedPrecisionGenerator(JsonGenerator delegate) {
            super(delegate);
        }

        @Override
        public void writeNumber(double value) throws IOException {
            delegate.writeNumber(String.format(Locale.ROOT, "%.6f", value));
        }

        @Override
        public void writeNumber(float value) throws IOException {
            delegate.writeNumber(String.format(Locale.ROOT, "%.6f", value));
        }
    }
}

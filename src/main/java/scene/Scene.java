package scene;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A scene: the entities in it and the components on them
 * (Chapter 02 §2.3.1). The scene owns ids and names — both are
 * unique within a scene, and the scene enforces that, so a
 * duplicate can never be built in code, only found in a file
 * (where the loader rejects it).
 *
 * <p>Names are stored on the entity, not as a component entry:
 * {@code getComponent(entity, Name.class)} synthesises a
 * {@code Name} from the entity name, so there is exactly one source
 * of truth. Adding a {@code Name} component renames the entity.</p>
 *
 * <p>Unknown components — component types this build does not know
 * yet — are kept as raw JSON and re-saved verbatim by the
 * serializer (Chapter 02 §2.4.1, forward compatibility: an editor
 * from a later phase can open an older scene without destroying
 * data it does not understand yet). The optional top-level
 * {@code "editor"} block is kept the same way.</p>
 */
public final class Scene {

    private final String name;
    private final Map<Long, Entity> entities = new LinkedHashMap<>();
    private final Map<Entity, Map<Class<? extends Component>, Component>> components = new HashMap<>();
    private final Map<String, Entity> byName = new HashMap<>();
    private final Map<Entity, Map<String, JsonNode>> unknownComponents = new HashMap<>();
    private JsonNode editorBlock;
    private Fog fog;
    /** The scene's EFX reverb preset name (Chapter 05 §5.5); "none" when unset. */
    private String audioReverbPreset = "none";
    private long nextId = 1;

    public Scene(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A scene needs a non-blank name");
        }
        this.name = name;
    }

    /** The scene name, from the file header. */
    public String name() {
        return name;
    }

    /**
     * Creates an entity with the given name and the next free id.
     * Throws {@code IllegalArgumentException} on a blank or duplicate
     * name — names are unique within a scene.
     */
    public Entity createEntity(String name) {
        checkName(name);
        if (byName.containsKey(name)) {
            throw new IllegalArgumentException(
                    "An entity named '" + name + "' already exists in scene '" + this.name + "'");
        }
        return addEntity(new Entity(nextId++), name);
    }

    /**
     * Creates an entity with a specific id (the id from a scene
     * file). For {@link SceneSerializer} only. Later
     * {@link #createEntity} calls never reuse an id from a file.
     */
    Entity createEntityWithId(long id, String name) {
        checkName(name);
        if (entities.containsKey(id)) {
            throw new IllegalArgumentException("An entity with id " + id + " already exists");
        }
        if (byName.containsKey(name)) {
            throw new IllegalArgumentException(
                    "An entity named '" + name + "' already exists in scene '" + this.name + "'");
        }
        nextId = Math.max(nextId, id + 1);
        return addEntity(new Entity(id), name);
    }

    private Entity addEntity(Entity entity, String name) {
        entities.put(entity.id, entity);
        components.put(entity, new HashMap<>());
        unknownComponents.put(entity, new LinkedHashMap<>());
        byName.put(name, entity);
        return entity;
    }

    private static void checkName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("An entity needs a non-blank name");
        }
    }

    /**
     * Destroys an entity and, with it, its descendants: a child
     * whose parent no longer exists would be a dangling parent, and
     * a dangling parent is an invalid state (Chapter 02 §2.4.1), so
     * the subtree goes with the parent rather than being orphaned.
     */
    public void destroyEntity(Entity entity) {
        requireKnown(entity);
        for (Entity child : childrenOf(entity)) {
            destroyEntity(child);
        }
        components.remove(entity);
        unknownComponents.remove(entity);
        entities.remove(entity.id);
        byName.values().remove(entity);
    }

    /** All entities, in id order. */
    public List<Entity> entities() {
        List<Entity> result = new ArrayList<>(entities.values());
        result.sort((a, b) -> Long.compare(a.id, b.id));
        return result;
    }

    /** The entity with this id, or null if there is none. */
    public Entity getEntity(long id) {
        return entities.get(id);
    }

    /** The number of entities in the scene. */
    public int entityCount() {
        return entities.size();
    }

    /**
     * Replaces this scene's contents with another scene's —
     * entities (with their ids), components, unknown components,
     * editor block, fog and id assignment, all copied as-is.
     * Play mode (Chapter 04 §4.7) restores into the live scene
     * object this way: the scene file is byte-identical to before
     * Play, and the selection and undo stack — which hold this
     * scene object — keep working against the restored contents,
     * instead of pointing at a discarded scene. The source is
     * untouched. Copying into itself is a no-op.
     */
    public void copyFrom(Scene other) {
        if (other == this) {
            return;
        }
        entities.clear();
        components.clear();
        unknownComponents.clear();
        byName.clear();
        entities.putAll(other.entities);
        for (Map.Entry<Entity, Map<Class<? extends Component>, Component>> entry
                : other.components.entrySet()) {
            components.put(entry.getKey(), new HashMap<>(entry.getValue()));
        }
        for (Map.Entry<Entity, Map<String, JsonNode>> entry : other.unknownComponents.entrySet()) {
            unknownComponents.put(entry.getKey(), new LinkedHashMap<>(entry.getValue()));
        }
        byName.putAll(other.byName);
        editorBlock = other.editorBlock;
        fog = other.fog;
        audioReverbPreset = other.audioReverbPreset;
        nextId = other.nextId;
    }

    /** Removes every entity and resets id assignment. */
    public void clear() {
        entities.clear();
        components.clear();
        unknownComponents.clear();
        byName.clear();
        editorBlock = null;
        fog = null;
        audioReverbPreset = "none";
        nextId = 1;
    }

    /**
     * Adds a component to an entity, replacing any component of the
     * same type. Adding a {@link Name} renames the entity (with the
     * de-duplication rule from {@link #rename}).
     */
    public <T extends Component> void addComponent(Entity entity, T component) {
        requireKnown(entity);
        if (component instanceof Name name) {
            rename(entity, name.value());
            return;
        }
        components.get(entity).put(component.getClass(), component);
    }

    /** The component of this type on the entity, or null if absent. */
    @SuppressWarnings("unchecked")
    public <T extends Component> T getComponent(Entity entity, Class<T> type) {
        requireKnown(entity);
        if (type == Name.class) {
            return (T) new Name(nameOf(entity));
        }
        return (T) components.get(entity).get(type);
    }

    /** True when the entity carries a component of this type (every entity has a {@link Name}). */
    public <T extends Component> boolean hasComponent(Entity entity, Class<T> type) {
        return getComponent(entity, type) != null;
    }

    /**
     * Removes a component of this type. Removing a {@link Name} is
     * not allowed — an entity always has a name.
     */
    public <T extends Component> void removeComponent(Entity entity, Class<T> type) {
        requireKnown(entity);
        if (type == Name.class) {
            throw new UnsupportedOperationException("An entity always has a Name; rename it instead");
        }
        components.get(entity).remove(type);
    }

    /** Entities carrying a component of this type, in id order. */
    public <T extends Component> List<Entity> entitiesWith(Class<T> type) {
        List<Entity> result = new ArrayList<>();
        for (Entity entity : entities()) {
            if (hasComponent(entity, type)) {
                result.add(entity);
            }
        }
        return result;
    }

    /** Entities carrying components of both types, in id order. */
    public <A extends Component, B extends Component> List<Entity> entitiesWith(Class<A> a, Class<B> b) {
        List<Entity> result = new ArrayList<>();
        for (Entity entity : entities()) {
            if (hasComponent(entity, a) && hasComponent(entity, b)) {
                result.add(entity);
            }
        }
        return result;
    }

    /** The entity's name. */
    public String nameOf(Entity entity) {
        requireKnown(entity);
        for (Map.Entry<String, Entity> entry : byName.entrySet()) {
            if (entry.getValue().equals(entity)) {
                return entry.getKey();
            }
        }
        throw new IllegalStateException("Entity " + entity.id + " has no name");
    }

    /**
     * Renames an entity, de-duplicating the way the editor does
     * (Chapter 02 §2.8): if the name is taken, {@code " (2)"},
     * {@code " (3)"} and so on are appended until it is free.
     * Renaming to the entity's own current name is a no-op.
     */
    public void rename(Entity entity, String name) {
        requireKnown(entity);
        checkName(name);
        String current = nameOf(entity);
        if (current.equals(name)) {
            return;
        }
        String candidate = name;
        int suffix = 2;
        while (byName.containsKey(candidate)) {
            candidate = name + " (" + suffix++ + ")";
        }
        byName.remove(current);
        byName.put(candidate, entity);
    }

    /** The direct children of an entity: entities whose {@link Parent} points at it, in id order. */
    public List<Entity> childrenOf(Entity entity) {
        requireKnown(entity);
        List<Entity> result = new ArrayList<>();
        for (Entity candidate : entities()) {
            Parent parent = getComponent(candidate, Parent.class);
            if (parent != null && parent.parentEntityId() == entity.id) {
                result.add(candidate);
            }
        }
        return result;
    }

    /** Stores raw JSON for a component type this build does not know, to be re-saved verbatim. */
    public void addUnknownComponent(Entity entity, String type, JsonNode data) {
        requireKnown(entity);
        unknownComponents.get(entity).put(type, data);
    }

    /** The unknown components on an entity, by type name, in the order they were loaded. */
    public Map<String, JsonNode> unknownComponents(Entity entity) {
        requireKnown(entity);
        return Collections.unmodifiableMap(unknownComponents.get(entity));
    }

    /** Stores the top-level {@code "editor"} block, to be re-saved verbatim. Null clears it. */
    public void setEditorBlock(JsonNode editorBlock) {
        this.editorBlock = editorBlock;
    }

    /** The top-level {@code "editor"} block, or null if the scene has none. */
    public JsonNode editorBlock() {
        return editorBlock;
    }

    /** Scene-level exponential height fog, or null when fog is disabled. */
    public Fog fog() {
        return fog;
    }

    /** Sets scene-level fog; null disables it. */
    public void setFog(Fog fog) {
        this.fog = fog;
    }

    /**
     * The scene's EFX reverb preset name (Chapter 05 §5.5), from
     * the top-level {@code "audio"} block — "none" when the scene
     * names no preset. The name is stored, not the enum, so the
     * scene package does not depend on the audio package.
     */
    public String audioReverbPreset() {
        return audioReverbPreset;
    }

    /** Sets the scene's reverb preset name (blank or null means "none"). */
    public void setAudioReverbPreset(String preset) {
        this.audioReverbPreset = preset == null || preset.isBlank() ? "none" : preset;
    }

    private void requireKnown(Entity entity) {
        if (entity == null || !entities.containsKey(entity.id)) {
            throw new IllegalArgumentException("Unknown entity: " + entity);
        }
    }
}

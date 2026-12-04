package scene;

/**
 * An entity: an id and nothing else (Chapter 02 §2.3.1). All data
 * lives in components; systems find entities by the components they
 * carry. Ids are opaque and never reused within a scene load; across
 * a save/load boundary only the id matters, never the object
 * identity.
 */
public final class Entity {

    /** The entity's id, unique within its scene. */
    public final long id;

    public Entity(long id) {
        this.id = id;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Entity entity && entity.id == id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }

    @Override
    public String toString() {
        return "Entity{" + id + "}";
    }
}

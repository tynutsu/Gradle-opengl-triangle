package scene;

/**
 * Parents this entity under another one (Chapter 02 §2.3.2). The
 * hierarchy is one component, not the organising principle of the
 * engine: the child's world matrix is its local matrix composed
 * with the parent's, computed by {@link TransformSystem}.
 *
 * <p>A parent id that does not exist is a load error, never a
 * silently misplaced object, and a parent cycle is a load error
 * too — both are checked by {@link SceneSerializer} before any
 * entity is built.</p>
 */
public final class Parent implements Component {

    /** The id of the parent entity, as written in the scene file. */
    private final long parentEntityId;

    public Parent(long parentEntityId) {
        this.parentEntityId = parentEntityId;
    }

    public long parentEntityId() {
        return parentEntityId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Parent parent && parentEntityId == parent.parentEntityId;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(parentEntityId);
    }

    @Override
    public String toString() {
        return "Parent{" + parentEntityId + "}";
    }
}

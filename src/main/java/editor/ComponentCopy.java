package editor;

import scene.Component;
import scene.Name;
import scene.Transform;

/**
 * Copies of components for undo commands. Most components are
 * immutable value objects, so the instance itself is the copy —
 * but {@link Transform} is mutable (its setters mark it dirty),
 * so a command must hold a snapshot taken at construction time,
 * never a reference to the live transform it is about to change.
 */
final class ComponentCopy {

    private ComponentCopy() {
    }

    /** A copy of a component: a fresh {@link Transform}, the same instance for anything else. */
    static Component copy(Component component) {
        if (component instanceof Transform transform) {
            return copyTransform(transform);
        }
        if (component instanceof Name name) {
            return new Name(name.value());
        }
        return component;
    }

    /** A fresh transform with the same position, rotation and scale. */
    static Transform copyTransform(Transform transform) {
        return new Transform(transform.position(), transform.rotationEulerDegrees(), transform.scale());
    }
}

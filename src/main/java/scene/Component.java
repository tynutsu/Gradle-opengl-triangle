package scene;

/**
 * Marker for a component: plain data attached to an entity, no logic,
 * no engine references (Chapter 02 §2.3.1). A component that needs a
 * GPU resource holds an asset id (a string), never the GPU object.
 * Systems hold the logic; components hold the data.
 */
public interface Component {
    // Marker only.
}

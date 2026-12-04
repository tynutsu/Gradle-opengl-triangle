package scene;

/**
 * A system: logic that runs over a scene once per frame
 * (Chapter 02 §2.3.1). Systems contain logic only and run in the
 * fixed order declared in {@link SystemScheduler}.
 */
public interface System {

    /** Runs this system over the scene for one frame. {@code deltaTime} is clamped (see {@link SystemScheduler}). */
    void update(Scene scene, float deltaTime);
}

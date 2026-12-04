package scene;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit layer: the scheduler's fixed order and dt clamping — no GL
 * context, no files. Fails if systems run out of order or a hitch
 * reaches a system unclamped.
 */
@Tag("unit")
public class SystemSchedulerTest {

    private static final class RecordingSystem implements System {
        private final String name;
        private final List<String> log;
        private float lastDeltaTime = Float.NaN;

        private RecordingSystem(String name, List<String> log) {
            this.name = name;
            this.log = log;
        }

        @Override
        public void update(Scene scene, float deltaTime) {
            log.add(name);
            lastDeltaTime = deltaTime;
        }
    }

    @Test
    void systemsRunInDeclaredOrder() {
        List<String> log = new ArrayList<>();
        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new RecordingSystem("late", log), 10);
        scheduler.add(new RecordingSystem("first", log), 0);
        scheduler.add(new RecordingSystem("middle", log), 5);

        scheduler.update(new Scene("Test"), 1.0f / 60.0f);
        assertEquals(List.of("first", "middle", "late"), log);
    }

    @Test
    void equalOrdersRunInInsertionOrder() {
        List<String> log = new ArrayList<>();
        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(new RecordingSystem("a", log), 0);
        scheduler.add(new RecordingSystem("b", log), 0);

        scheduler.update(new Scene("Test"), 1.0f / 60.0f);
        assertEquals(List.of("a", "b"), log);
    }

    @Test
    void deltaTimeIsClampedToOneTenthOfASecond() {
        List<String> log = new ArrayList<>();
        RecordingSystem system = new RecordingSystem("only", log);
        SystemScheduler scheduler = new SystemScheduler();
        scheduler.add(system, 0);

        scheduler.update(new Scene("Test"), 5.0f);
        assertEquals(0.1f, system.lastDeltaTime, 1e-6f, "A 5 s hitch must not reach the system");
        scheduler.update(new Scene("Test"), 1.0f / 60.0f);
        assertEquals(1.0f / 60.0f, system.lastDeltaTime, 1e-6f, "A normal frame passes through");
    }
}

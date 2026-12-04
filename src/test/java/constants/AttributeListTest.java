package constants;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static constants.AttributeList.POSITIONS;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit layer: locks in the attribute indices. Fails if the positions
 * attribute moves from location 0.
 * Created by tynut on 12/09/2016.
 * Migrated from JUnit 4 to JUnit 5 (Jupiter).
 */
@Tag("unit")
public class AttributeListTest {

    @Test
    public void testAttributes() {
        assertTrue(POSITIONS == 0);
    }
}

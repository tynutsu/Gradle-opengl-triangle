package constants;

import org.junit.jupiter.api.Test;

import static constants.AttributeList.POSITIONS;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Created by tynut on 12/09/2016.
 * Migrated from JUnit 4 to JUnit 5 (Jupiter).
 */
public class AttributeListTest {

    @Test
    public void testAttributes() {
        assertTrue(POSITIONS == 0);
    }
}

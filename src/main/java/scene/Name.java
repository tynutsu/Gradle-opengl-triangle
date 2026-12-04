package scene;

import java.util.Objects;

/**
 * The entity's name (Chapter 02 §2.3.2). Unique within a scene: the
 * loader errors on a duplicate name in the file, and
 * {@link Scene#rename} de-duplicates by appending {@code " (2)"},
 * {@code " (3)"} — the editor rule from Chapter 02 §2.8.
 *
 * <p>The name is stored on the entity itself, not as a separate
 * component entry: {@link Scene} synthesises a {@code Name} from the
 * entity name, so there is exactly one source of truth for it.</p>
 */
public final class Name implements Component {

    private final String value;

    public Name(String value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Name name && value.equals(name.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return "Name{" + value + "}";
    }
}

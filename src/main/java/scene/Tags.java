package scene;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Tags on an entity (Chapter 15 §15.6): free-form labels a
 * system can query, distinct from components (which carry
 * data) and from physics layers (which decide collision).
 * The cutaway system reads the {@link #ROOF} tag — a roof is
 * a tag, not a collision layer (Issue 20) — and a level
 * author tags a roof by naming it, not by putting it on a
 * layer.
 *
 * <p>Tags are lower-case by convention and normalised on
 * construction, so {@code "Roof"} and {@code "roof"} are the
 * same tag; a scene file that writes {@code "Roof"} loads as
 * {@code "roof"} and saves that way.</p>
 */
public final class Tags implements Component {

    /**
     * An entity tagged ROOF is a roof: the cutaway hides it
     * when the camera is isometric or top-down and the roof
     * is between the camera and the focus (Chapter 15 §15.6).
     */
    public static final String ROOF = "roof";

    private final Set<String> tags;

    /** Tags from a set (copied; blank tags are rejected). */
    public Tags(Set<String> tags) {
        Objects.requireNonNull(tags, "tags");
        Set<String> normalised = new LinkedHashSet<>();
        for (String tag : tags) {
            normalised.add(requireTag(tag));
        }
        this.tags = Collections.unmodifiableSet(normalised);
    }

    /** Tags from individual names, e.g. {@code new Tags(Tags.ROOF)}. */
    public Tags(String... tags) {
        this(Set.of(tags));
    }

    private static String requireTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new IllegalArgumentException("A tag must be a non-blank string");
        }
        return tag.toLowerCase(java.util.Locale.ROOT);
    }

    /** True when this entity carries {@code tag}. */
    public boolean has(String tag) {
        return tag != null && tags.contains(tag.toLowerCase(java.util.Locale.ROOT));
    }

    /** The tags, in the order they were given. */
    public Set<String> tags() {
        return tags;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Tags that && tags.equals(that.tags);
    }

    @Override
    public int hashCode() {
        return tags.hashCode();
    }

    @Override
    public String toString() {
        return "Tags" + tags;
    }
}

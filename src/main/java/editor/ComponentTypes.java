package editor;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import audio.AudioManager;
import audio.AudioSource;
import scene.Camera;
import scene.Component;
import scene.IrradianceProbe;
import scene.Light;
import scene.MeshRenderer;
import scene.SpriteRenderer;
import scene.TextRenderer;
import scene.Transform;
import scene.Vec3;

/**
 * The component types the details panel can add (Chapter 04
 * §4.4): a small registry, so a new phase adds its components
 * to the editor by registering here, without editing the editor.
 * Each entry knows its default component. {@code Parent} is not
 * listed — parenting is the outliner's reparent, not a details
 * field — and neither is {@code Name}: every entity already has
 * one, and renaming is a details edit.
 */
public final class ComponentTypes {

    /** One addable component type: its name and its default value. */
    public record Descriptor(String name, Supplier<Component> factory) {
    }

    private static final List<Descriptor> TYPES = List.of(
            new Descriptor("Transform", Transform::new),
            new Descriptor("MeshRenderer", () -> new MeshRenderer("primitive:cube")),
            new Descriptor("Camera", Camera::new),
            new Descriptor("Light", () -> new Light(Light.Type.POINT, new Vec3(1, 0.9f, 0.7f),
                    2.0f, 8.0f, Light.DEFAULT_INNER_CONE_DEGREES,
                    Light.DEFAULT_OUTER_CONE_DEGREES, false, Light.DEFAULT_SHADOW_MAP_SIZE)),
            new Descriptor("SpriteRenderer", () -> new SpriteRenderer("textures/checker.png",
                    100.0f, false, true, 0)),
            new Descriptor("TextRenderer", () -> new TextRenderer("Text", 0.25f, Vec3.ONE,
                    false, true, 0)),
            new Descriptor("IrradianceProbe", () -> new IrradianceProbe(5.0f)),
            new Descriptor("AudioSource", () -> new AudioSource(
                    AudioManager.TEST_SOUND_CLIP)));

    private ComponentTypes() {
    }

    /** All addable component types, in the order the dropdown shows them. */
    public static List<Descriptor> all() {
        return TYPES;
    }

    /** The descriptor for a type name, if it is addable. */
    public static Optional<Descriptor> byName(String name) {
        return TYPES.stream().filter(type -> type.name().equals(name)).findFirst();
    }

    /** The type names the entity does not already have, in dropdown order. */
    public static List<String> missingNames(scene.Scene scene, scene.Entity entity) {
        return TYPES.stream()
                .filter(type -> !hasComponent(scene, entity, type.name()))
                .map(Descriptor::name)
                .toList();
    }

    private static boolean hasComponent(scene.Scene scene, scene.Entity entity, String typeName) {
        return switch (typeName) {
            case "Transform" -> scene.hasComponent(entity, Transform.class);
            case "MeshRenderer" -> scene.hasComponent(entity, MeshRenderer.class);
            case "Camera" -> scene.hasComponent(entity, Camera.class);
            case "Light" -> scene.hasComponent(entity, Light.class);
            case "SpriteRenderer" -> scene.hasComponent(entity, SpriteRenderer.class);
            case "TextRenderer" -> scene.hasComponent(entity, TextRenderer.class);
            case "IrradianceProbe" -> scene.hasComponent(entity, IrradianceProbe.class);
            case "AudioSource" -> scene.hasComponent(entity, AudioSource.class);
            default -> false;
        };
    }
}

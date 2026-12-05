package renderEngine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import scene.Entity;
import scene.IrradianceProbe;
import scene.Light;
import scene.MeshRenderer;
import scene.Scene;
import scene.Transform;
import scene.Vec3;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class IrradianceProbeBakerTest {

    @TempDir
    Path temp;

    @Test
    void bakeIsDeterministicAndVariesWithProbePosition() throws Exception {
        Path assets = temp.resolve("assets");
        Files.createDirectories(assets.resolve("materials"));
        Files.writeString(assets.resolve("materials/emissive.material.json"), """
                {"format":"material","formatVersion":1,"name":"emissive",
                 "albedo":[1,1,1],"emissive":[1,0.1,0.05],"emissiveIntensity":3}
                """);

        Scene scene = new Scene("Spatial Bake");
        Entity emitter = scene.createEntity("Emitter");
        scene.addComponent(emitter, new Transform(Vec3.ZERO, Vec3.ZERO, new Vec3(3, 3, 1)));
        scene.addComponent(emitter, new MeshRenderer(
                "primitive:quad", "materials/emissive.material.json", true, 0));
        Entity nearProbe = addProbe(scene, "Near Probe", new Vec3(0, 0, 1));
        Entity farProbe = addProbe(scene, "Far Probe", new Vec3(0, 0, 5));

        IrradianceProbeBaker baker = new IrradianceProbeBaker(assets);
        assertEquals(2, baker.bake(scene));
        float[] near = scene.getComponent(nearProbe, IrradianceProbe.class).coefficients();
        float[] far = scene.getComponent(farProbe, IrradianceProbe.class).coefficients();
        assertNotEquals(Arrays.toString(near), Arrays.toString(far),
                "a nearby emissive surface should produce spatially different probe data");
        assertTrue(near[0] > near[2], "the nearby emitter should contribute warm irradiance");

        assertEquals(2, baker.bake(scene));
        assertTrue(Arrays.equals(near, scene.getComponent(nearProbe, IrradianceProbe.class).coefficients()));
        assertTrue(Arrays.equals(far, scene.getComponent(farProbe, IrradianceProbe.class).coefficients()));
    }

    @Test
    void bakeIncludesDirectSceneLighting() throws Exception {
        Scene scene = new Scene("Lit Bake");
        Entity surface = scene.createEntity("Surface");
        scene.addComponent(surface, new Transform(Vec3.ZERO, Vec3.ZERO, new Vec3(4, 4, 1)));
        scene.addComponent(surface, new MeshRenderer("primitive:quad", "material:white", true, 0));
        Entity probeEntity = addProbe(scene, "Probe", new Vec3(0, 0, 1));
        IrradianceProbeBaker baker = new IrradianceProbeBaker(temp.resolve("assets"));
        baker.bake(scene);
        float[] skyOnly = scene.getComponent(probeEntity, IrradianceProbe.class).coefficients();

        Entity sun = scene.createEntity("Sun");
        scene.addComponent(sun, new Light(Light.Type.DIRECTIONAL, Vec3.ONE, 4,
                Light.DEFAULT_RANGE, Light.DEFAULT_INNER_CONE_DEGREES,
                Light.DEFAULT_OUTER_CONE_DEGREES, false, Light.DEFAULT_SHADOW_MAP_SIZE));
        baker.bake(scene);
        float[] lit = scene.getComponent(probeEntity, IrradianceProbe.class).coefficients();
        assertTrue(lit[0] > skyOnly[0], "directional light should increase baked diffuse irradiance");
    }

    private static Entity addProbe(Scene scene, String name, Vec3 position) {
        Entity entity = scene.createEntity(name);
        scene.addComponent(entity, new Transform(position, Vec3.ZERO, Vec3.ONE));
        scene.addComponent(entity, new IrradianceProbe(6));
        return entity;
    }
}

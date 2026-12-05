package applicationMain;

import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import renderEngine.IrradianceProbeBaker;
import scene.Scene;
import scene.SceneLoadException;
import scene.SceneSerializer;

/** Command-line entry point for deterministic diffuse probe baking. */
public final class IrradianceBakeMain {

    private static final Logger LOGGER = LoggerFactory.getLogger(IrradianceBakeMain.class);

    private IrradianceBakeMain() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException(
                    "Usage: bakeIrradiance <input-scene.scene.json> <output-scene.scene.json>");
        }
        Path input = Path.of(args[0]);
        Path output = Path.of(args[1]);
        SceneSerializer serializer = new SceneSerializer();
        final Scene scene;
        try {
            scene = serializer.load(input);
        } catch (SceneLoadException e) {
            throw new IllegalStateException("Cannot load scene " + input + ": " + e.getMessage(), e);
        }
        int count = new IrradianceProbeBaker(Path.of("assets")).bake(scene);
        serializer.save(scene, output);
        LOGGER.info("Baked {} irradiance probes from '{}' into '{}'", count, input, output);
    }
}

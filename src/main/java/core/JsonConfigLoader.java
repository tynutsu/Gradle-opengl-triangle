package core;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses a JSON config file into a flat {@code Map<String, Object>}.
 * One parser for the whole project (ADR 0002: Jackson) — the scene
 * format, settings and saves will all go through this library, never
 * a second JSON parser.
 */
final class JsonConfigLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonConfigLoader() {
        // Static helper only; never instantiated.
    }

    /** Parses {@code path} as a JSON object, or returns an empty map if the file is absent. */
    static Map<String, Object> load(Path path) throws IOException {
        if (!Files.exists(path)) {
            return Map.of();
        }
        try (InputStream in = Files.newInputStream(path)) {
            Map<String, Object> parsed =
                    MAPPER.readValue(in, new TypeReference<LinkedHashMap<String, Object>>() {});
            return parsed == null ? Map.of() : parsed;
        }
    }
}

package renderEngine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Resolves material ids to {@link Material}s (Chapter 03 §3.4.1).
 * Two kinds of id exist:
 *
 * <ul>
 *   <li>Built-ins: {@code material:white} (the Phase 1 default),
 *       {@code material:orange} (the default scene's triangle —
 *       saturated, so it reads against the editor's dark sky)
 *       and {@code material:magenta} (the missing-material
 *       fallback). All are always available.</li>
 *   <li>File materials: an asset id under {@code assets/}, e.g.
 *       {@code materials/steel.material.json}, loaded from the
 *       file on first use and cached.</li>
 * </ul>
 *
 * <p>An unknown material id is a load-time WARN (once per id)
 * and the entity renders with the magenta material — the same
 * rule as the magenta cube for a missing mesh: a missing
 * material is an authoring mistake, and a magenta surface in
 * the scene is impossible to miss. A material file that fails
 * to parse is the same: WARN, magenta, and the reason in the
 * log — never a crash, never an invisible entity.</p>
 *
 * <p>Materials are reloaded by {@link #reload(String)} when the
 * hot-reload service reports a material file changed; the
 * renderer picks up the new material on the next frame because
 * it asks this library every frame (Issue 07's hot reload,
 * extended to materials in Issue 08).</p>
 */
public final class MaterialLibrary {

    private static final Logger LOG = LoggerFactory.getLogger(MaterialLibrary.class);

    private final Path assetsRoot;
    private final Map<String, Material> cache = new HashMap<>();
    private final Set<String> warnedUnknownIds = new HashSet<>();

    /** Creates a library rooted at the assets directory (the directory that holds {@code materials/}). */
    public MaterialLibrary(Path assetsRoot) {
        this.assetsRoot = assetsRoot;
    }

    /**
     * The material for an id. Returns the magenta fallback (with
     * a WARN, once per id) for an unknown id or a file that
     * cannot be read or parsed.
     */
    public Material materialFor(String materialAssetId, String entityName) {
        if ("material:white".equals(materialAssetId)) {
            return Material.WHITE;
        }
        if ("material:orange".equals(materialAssetId)) {
            return Material.ORANGE;
        }
        if ("material:magenta".equals(materialAssetId)) {
            return Material.MAGENTA;
        }
        Material cached = cache.get(materialAssetId);
        if (cached != null) {
            return cached;
        }
        Path file = assetsRoot.resolve(materialAssetId);
        if (!Files.isRegularFile(file)) {
            if (warnedUnknownIds.add(materialAssetId)) {
                LOG.warn("Unknown material '{}' on entity '{}': rendering with the magenta material instead",
                        materialAssetId, entityName);
            }
            return Material.MAGENTA;
        }
        try {
            Material material = Material.fromJson(Files.readString(file));
            cache.put(materialAssetId, material);
            return material;
        } catch (IOException | IllegalArgumentException e) {
            if (warnedUnknownIds.add(materialAssetId)) {
                LOG.warn("Material '{}' on entity '{}' could not be loaded ({}): "
                        + "rendering with the magenta material instead",
                        materialAssetId, entityName, e.getMessage());
            }
            return Material.MAGENTA;
        }
    }

    /**
     * Re-reads a file material from disk, replacing the cached
     * copy. Called by the hot-reload service when a material
     * file changes. A reload that fails keeps the old material
     * and logs a WARN — a half-written file during a save must
     * not turn the scene magenta.
     */
    public void reload(String materialAssetId) {
        if ("material:white".equals(materialAssetId) || "material:orange".equals(materialAssetId)
                || "material:magenta".equals(materialAssetId)) {
            return;
        }
        Path file = assetsRoot.resolve(materialAssetId);
        try {
            Material material = Material.fromJson(Files.readString(file));
            cache.put(materialAssetId, material);
            LOG.info("Reloaded material '{}' from {}", materialAssetId, file);
        } catch (IOException | IllegalArgumentException e) {
            LOG.warn("Hot reload of material '{}' failed ({}); keeping the previous version",
                    materialAssetId, e.getMessage());
        }
    }

    /**
     * Drops a file material from the cache, so the next lookup
     * re-reads it from disk. Called by the hot-reload service
     * when a material file is deleted: the next frame then
     * reports the material as unknown and renders magenta,
     * instead of silently keeping a deleted file's material.
     */
    public void invalidate(String materialAssetId) {
        cache.remove(materialAssetId);
        warnedUnknownIds.remove(materialAssetId);
    }

    /** The material ids currently cached (file materials only; built-ins are not cached). */
    public Set<String> cachedMaterialIds() {
        return Set.copyOf(cache.keySet());
    }
}

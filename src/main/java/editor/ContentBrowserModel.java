package editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import assets.AssetDatabase;
import assets.AssetRecord;

/**
 * The content browser's data (Chapter 04 §4.4): a grid of asset
 * cards (thumbnail, name, type), a folder tree on the left and a
 * breadcrumb at the top. Pure logic over the asset database — no
 * GL, no widgets — so folders, search and selection are
 * unit-testable. The editor draws the grid and handles the drags;
 * this class only decides what is shown.
 *
 * <p>Folders come from the asset ids themselves ("textures/",
 * "materials/", "scenes/"): the database has no folder concept,
 * and the ids already carry the tree. A blank search shows the
 * current folder; a search covers file names and asset types
 * across every folder, so a search for "png" finds textures
 * wherever they live.
 */
public final class ContentBrowserModel {

    private ContentBrowserModel() {
    }

    /** The folder part of an asset id ("" for the root). */
    public static String folderOf(String assetId) {
        int slash = assetId.lastIndexOf('/');
        return slash < 0 ? "" : assetId.substring(0, slash);
    }

    /** The file name part of an asset id. */
    public static String fileNameOf(String assetId) {
        int slash = assetId.lastIndexOf('/');
        return slash < 0 ? assetId : assetId.substring(slash + 1);
    }

    /**
     * The subfolders of {@code folder}, sorted: every distinct
     * first path segment under it. The root's subfolders are the
     * top-level directories ("materials", "scenes", "textures").
     */
    public static List<String> subfolders(AssetDatabase database, String folder) {
        TreeSet<String> folders = new TreeSet<>();
        String prefix = folder == null || folder.isEmpty() ? "" : folder + "/";
        for (AssetRecord record : database.all()) {
            String assetFolder = folderOf(record.id());
            if (!assetFolder.startsWith(prefix)) {
                continue;
            }
            String rest = assetFolder.substring(prefix.length());
            if (rest.isEmpty()) {
                continue;
            }
            int slash = rest.indexOf('/');
            folders.add(slash < 0 ? rest : rest.substring(0, slash));
        }
        return new ArrayList<>(folders);
    }

    /** The breadcrumb for a folder: ["", "textures", "textures/brick"] for "textures/brick". */
    public static List<String> breadcrumb(String folder) {
        List<String> crumbs = new ArrayList<>();
        crumbs.add("");
        if (folder == null || folder.isEmpty()) {
            return crumbs;
        }
        String[] parts = folder.split("/");
        StringBuilder path = new StringBuilder();
        for (String part : parts) {
            if (path.length() > 0) {
                path.append('/');
            }
            path.append(part);
            crumbs.add(path.toString());
        }
        return crumbs;
    }

    /**
     * The assets to show: in the current folder when the search
     * is blank, everywhere when it is not. A search matches file
     * names and asset types, case-insensitively ("png" finds
     * textures, "scene" finds scenes). Results are sorted by id.
     * The root folder ("") shows the whole library — the assets
     * root holds no files directly, so a root that showed only
     * its own files would open empty.
     */
    public static List<AssetRecord> visible(AssetDatabase database, String folder, String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String currentFolder = folder == null ? "" : folder;
        List<AssetRecord> result = new ArrayList<>();
        for (AssetRecord record : database.all()) {
            if (needle.isEmpty()) {
                if (currentFolder.isEmpty() || folderOf(record.id()).equals(currentFolder)) {
                    result.add(record);
                }
            } else if (fileNameOf(record.id()).toLowerCase(Locale.ROOT).contains(needle)
                    || record.type().toLowerCase(Locale.ROOT).contains(needle)
                    || record.id().toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(record);
            }
        }
        result.sort((a, b) -> a.id().compareTo(b.id()));
        return result;
    }

    /** How many entities in the scene reference an asset id (the delete usage check's input). */
    public static int usageCount(scene.Scene scene, String assetId) {
        int count = 0;
        for (scene.Entity entity : scene.entities()) {
            scene.MeshRenderer mesh = scene.getComponent(entity, scene.MeshRenderer.class);
            if (mesh != null && (assetId.equals(mesh.meshAssetId())
                    || assetId.equals(mesh.materialAssetId()))) {
                count++;
            }
            scene.SpriteRenderer sprite = scene.getComponent(entity, scene.SpriteRenderer.class);
            if (sprite != null && assetId.equals(sprite.textureAssetId())) {
                count++;
            }
        }
        return count;
    }
}

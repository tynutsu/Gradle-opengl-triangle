package editor;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;

import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import renderEngine.PbrRenderer;
import renderEngine.TestGlContext;
import renderEngine.UiRenderer;
import scene.Scene;
import scene.SceneSerializer;
import ui.minimal.UiContext;
import ui.minimal.UiDrawList;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.glReadPixels;

/**
 * Visual layer (ADR 0003): one editor frame — the reference scene
 * through the editor camera, with the five regions drawn over it —
 * captured and compared against a golden PNG. Fails if the layout,
 * the viewport render or the UI changes beyond the documented
 * tolerance. Regenerate deliberately with
 * {@code ./gradlew testVisual -DupdateGolden=true} and review the
 * image before committing it.
 *
 * <p>Point checks pin the layout independently of the golden: the
 * toolbar background below the button row, the outliner panel,
 * and a viewport pixel that must be the editor's dark sky, not
 * a panel colour.
 */
@Tag("visual")
public class EditorVisualTest {

    // 1024x576, not 512x288: at 288px tall the outliner is only
    // 40px high and the panels are unreadable; the editor golden
    // needs room for the five regions to actually show.
    private static final int WIDTH = 1024;
    private static final int HEIGHT = 576;
    private static final int CHANNEL_TOLERANCE = 10;
    private static final double MAX_MISMATCH_FRACTION = 0.005;

    private static boolean glfwInitialised;

    @BeforeAll
    static void initGlfwOnce() {
        glfwInitialised = TestGlContext.init();
    }

    @AfterAll
    static void terminateGlfwOnce() {
        TestGlContext.terminate();
    }

    @Test
    void editorFrameMatchesGoldenAndLayoutPoints() throws Exception {
        assumeTrue(glfwInitialised, "GLFW could not initialise (no display). "
                + "On headless Linux run the tests with xvfb-run.");
        String goldenResource = "/renderEngine/golden-editor-16x9.png";
        Path goldenSourcePath = Paths.get("src/test/resources/renderEngine/golden-editor-16x9.png");
        Path actualPath = Paths.get("build/test-screenshots/editor-actual-16x9.png");

        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = backend.createContext(WIDTH, HEIGHT, "EditorVisualTest", false);
        ByteBuffer frame;
        try {
            context.makeCurrent();
            Scene scene = new SceneSerializer().load(
                    Paths.get("assets/scenes/reference-pbr.scene.json"));
            EditorCamera camera = new EditorCamera();
            EditorLayout layout = new EditorLayout();
            EditorSelection selection = new EditorSelection();
            selection.select(scene.getEntity(1));
            EditorApp.EditorState state = new EditorApp.EditorState(scene,
                    Paths.get("assets/scenes/reference-pbr.scene.json"));
            // The golden shows the real browser: the repo's asset
            // database, rebuilt from the files on disk — never the
            // local .assetdb.json, which is gitignored and can be
            // stale on a checkout (a stale one once showed only
            // scenes, and the golden failed on a fresh clone).
            assets.AssetDatabase database = new assets.AssetDatabase(Paths.get("assets"));
            database.rebuild();
            state.database = database;
            EditorLayout.Regions regions = layout.regions(WIDTH, HEIGHT);
            UiContext ui = new UiContext();
            UiRenderer uiRenderer = new UiRenderer(backend);
            // The editor sizes its buttons from real font
            // metrics — the visual test does the same, so the
            // golden shows the real toolbar, not the estimate's.
            ui.setTextMetrics(uiRenderer::textWidth);
            UiDrawList drawList = EditorApp.buildUi(ui, InputSnapshot.idle(), state,
                    selection, camera, regions);
            PbrRenderer renderer = new PbrRenderer(backend, Paths.get("assets"));
            // The editor's darker sky (2026-12-07 editor UI
            // review, finding 7) — the visual test renders what
            // the editor renders.
            renderer.setSkyColours(EditorApp.EDITOR_SKY_ZENITH, EditorApp.EDITOR_SKY_HORIZON);
            renderer.preload(scene);
            float aspect = regions.viewport().width() / regions.viewport().height();
            renderer.render(scene, context, camera.resolvedCamera(aspect), aspect);
            uiRenderer.render(drawList, WIDTH, HEIGHT);
            glFinish();

            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            frame = BufferUtils.createByteBuffer(WIDTH * HEIGHT * 4);
            glReadPixels(0, 0, WIDTH, HEIGHT, GL_RGBA, GL_UNSIGNED_BYTE, frame);
            renderer.clear();
            uiRenderer.clear();
        } finally {
            context.close();
        }

        // Toolbar background (42, 45, 52) below the button row:
        // the toolbar has no title bar any more (2026-12-07
        // editor UI review, finding 1 — the title bar pushed
        // the buttons out of the toolbar), so the old title-bar
        // point now reads the panel background.
        int[] toolbarPixel = pixelAt(frame, 512, 40);
        assertClose(toolbarPixel, new int[]{42, 45, 52, 255}, "toolbar background");
        // Outliner search field (30, 32, 38), right side.
        int[] searchPixel = pixelAt(frame, 900, 90);
        assertClose(searchPixel, new int[]{30, 32, 38, 255}, "outliner search field");
        // Outliner panel background (42, 45, 52), right side, past the row text.
        int[] outlinerPixel = pixelAt(frame, 1000, 130);
        assertClose(outlinerPixel, new int[]{42, 45, 52, 255}, "outliner panel");
        // Details panel background (42, 45, 52), below the component list.
        int[] detailsPixel = pixelAt(frame, 900, 300);
        assertClose(detailsPixel, new int[]{42, 45, 52, 255}, "details panel");
        // Viewport top: the editor's dark sky — dark, still
        // bluish, nothing like the old light-blue sky. Past the
        // overlay chip (measured width now, top-left), so it
        // reads the render.
        int[] viewportPixel = pixelAt(frame, 600, 60);
        // Measured dark sky: (124, 141, 166) editing, (109, 126,
        // 153) playing — dark, still bluish, nothing like the old
        // light-blue sky (~190, 220, 240).
        assertTrue(viewportPixel[0] < 150 && viewportPixel[1] < 170 && viewportPixel[2] < 190,
                "Viewport top should be the editor's dark sky, got "
                        + java.util.Arrays.toString(viewportPixel));
        assertTrue(viewportPixel[2] > viewportPixel[0] + 10,
                "Viewport top should still read bluish, got "
                        + java.util.Arrays.toString(viewportPixel));

        BufferedImage actual = frameToImage(frame, WIDTH, HEIGHT);
        Files.createDirectories(actualPath.getParent());
        ImageIO.write(actual, "png", actualPath.toFile());
        if (Boolean.getBoolean("updateGolden")) {
            Files.createDirectories(goldenSourcePath.getParent());
            ImageIO.write(actual, "png", goldenSourcePath.toFile());
            return;
        }
        BufferedImage golden = readGoldenImage(goldenResource, goldenSourcePath, actualPath);
        compareToGolden(actual, golden);
    }

    /**
     * Play mode (Chapter 04 §4.7): the same frame while playing —
     * Play/Pause/Stop in the toolbar, the "Playing - Stop to
     * edit" banners over the outliner and details, and the scene
     * through the game camera instead of the editor camera.
     * Compared against its own golden; regenerate deliberately
     * with {@code ./gradlew testVisual -DupdateGolden=true} and
     * review the image before committing it.
     */
    @Test
    void playFrameMatchesGoldenAndLayoutPoints() throws Exception {
        assumeTrue(glfwInitialised, "GLFW could not initialise (no display). "
                + "On headless Linux run the tests with xvfb-run.");
        String goldenResource = "/renderEngine/golden-editor-play-16x9.png";
        Path goldenSourcePath = Paths.get("src/test/resources/renderEngine/golden-editor-play-16x9.png");
        Path actualPath = Paths.get("build/test-screenshots/editor-play-actual-16x9.png");

        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context = backend.createContext(WIDTH, HEIGHT, "EditorPlayVisualTest", false);
        ByteBuffer frame;
        try {
            context.makeCurrent();
            Scene scene = new SceneSerializer().load(
                    Paths.get("assets/scenes/reference-pbr.scene.json"));
            EditorCamera camera = new EditorCamera();
            EditorLayout layout = new EditorLayout();
            EditorSelection selection = new EditorSelection();
            selection.select(scene.getEntity(1));
            EditorApp.EditorState state = new EditorApp.EditorState(scene,
                    Paths.get("assets/scenes/reference-pbr.scene.json"));
            assets.AssetDatabase database = new assets.AssetDatabase(Paths.get("assets"));
            database.rebuild();
            state.database = database;
            EditorLayout.Regions regions = layout.regions(WIDTH, HEIGHT);
            // Play, so the UI is the playing UI and the render
            // uses the game camera; the scheduler runs first, so
            // the game camera reads current world matrices.
            EditorApp.startPlay(state);
            scene.SystemScheduler scheduler = new scene.SystemScheduler();
            scheduler.add(new scene.TransformSystem(), 0);
            scheduler.update(scene, 1f / 60f);
            UiContext ui = new UiContext();
            UiRenderer uiRenderer = new UiRenderer(backend);
            ui.setTextMetrics(uiRenderer::textWidth);
            UiDrawList drawList = EditorApp.buildUi(ui, InputSnapshot.idle(), state,
                    selection, camera, regions);
            PbrRenderer renderer = new PbrRenderer(backend, Paths.get("assets"));
            renderer.setSkyColours(EditorApp.EDITOR_SKY_ZENITH, EditorApp.EDITOR_SKY_HORIZON);
            renderer.preload(scene);
            float aspect = regions.viewport().width() / regions.viewport().height();
            renderer.render(scene, context, PlayMode.gameCamera(scene, aspect), aspect);
            uiRenderer.render(drawList, WIDTH, HEIGHT);
            glFinish();

            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            frame = BufferUtils.createByteBuffer(WIDTH * HEIGHT * 4);
            glReadPixels(0, 0, WIDTH, HEIGHT, GL_RGBA, GL_UNSIGNED_BYTE, frame);
            renderer.clear();
            uiRenderer.clear();
        } finally {
            context.close();
        }

        // Toolbar background (42, 45, 52) below the button row —
        // no title bar any more (see the edit-mode test above).
        int[] toolbarPixel = pixelAt(frame, 512, 40);
        assertClose(toolbarPixel, new int[]{42, 45, 52, 255}, "toolbar background");
        // Outliner panel background (42, 45, 52), right side — the
        // banner panel, not the rows, while playing.
        int[] outlinerPixel = pixelAt(frame, 1000, 130);
        assertClose(outlinerPixel, new int[]{42, 45, 52, 255}, "outliner panel");
        // Viewport top: the editor's dark sky.
        int[] viewportPixel = pixelAt(frame, 600, 60);
        // Measured dark sky: (124, 141, 166) editing, (109, 126,
        // 153) playing — dark, still bluish, nothing like the old
        // light-blue sky (~190, 220, 240).
        assertTrue(viewportPixel[0] < 150 && viewportPixel[1] < 170 && viewportPixel[2] < 190,
                "Viewport top should be the editor's dark sky, got "
                        + java.util.Arrays.toString(viewportPixel));
        assertTrue(viewportPixel[2] > viewportPixel[0] + 10,
                "Viewport top should still read bluish, got "
                        + java.util.Arrays.toString(viewportPixel));

        BufferedImage actual = frameToImage(frame, WIDTH, HEIGHT);
        Files.createDirectories(actualPath.getParent());
        ImageIO.write(actual, "png", actualPath.toFile());
        if (Boolean.getBoolean("updateGolden")) {
            Files.createDirectories(goldenSourcePath.getParent());
            ImageIO.write(actual, "png", goldenSourcePath.toFile());
            return;
        }
        BufferedImage golden = readGoldenImage(goldenResource, goldenSourcePath, actualPath);
        compareToGolden(actual, golden);
    }

    /** Pixel at (x, y-from-top) in window pixels. */
    private static int[] pixelAt(ByteBuffer frame, int x, int yFromTop) {
        int yFromBottom = HEIGHT - 1 - yFromTop;
        int offset = (yFromBottom * WIDTH + x) * 4;
        return new int[]{
                frame.get(offset) & 0xFF, frame.get(offset + 1) & 0xFF,
                frame.get(offset + 2) & 0xFF, frame.get(offset + 3) & 0xFF};
    }

    private static void assertClose(int[] actual, int[] expected, String what) {
        for (int channel = 0; channel < 4; channel++) {
            assertTrue(Math.abs(actual[channel] - expected[channel]) <= CHANNEL_TOLERANCE,
                    what + " channel " + channel + ": expected "
                            + java.util.Arrays.toString(expected) + ", got "
                            + java.util.Arrays.toString(actual));
        }
    }

    private static BufferedImage frameToImage(ByteBuffer frame, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int offset = ((height - 1 - y) * width + x) * 4;
                int r = frame.get(offset) & 0xFF;
                int g = frame.get(offset + 1) & 0xFF;
                int b = frame.get(offset + 2) & 0xFF;
                int a = frame.get(offset + 3) & 0xFF;
                image.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return image;
    }

    private static BufferedImage readGoldenImage(String resource, Path sourcePath, Path actualPath)
            throws Exception {
        try (var input = EditorVisualTest.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Missing golden image " + sourcePath
                        + " — generate it with ./gradlew testVisual -DupdateGolden=true; "
                        + "the actual frame is at " + actualPath);
            }
            return ImageIO.read(input);
        }
    }

    private static void compareToGolden(BufferedImage actual, BufferedImage golden) {
        int different = 0;
        int total = WIDTH * HEIGHT;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int a = actual.getRGB(x, y);
                int g = golden.getRGB(x, y);
                int maxDiff = Math.max(Math.abs(((a >> 16) & 0xFF) - ((g >> 16) & 0xFF)),
                        Math.max(Math.abs(((a >> 8) & 0xFF) - ((g >> 8) & 0xFF)),
                                Math.abs((a & 0xFF) - (g & 0xFF))));
                if (maxDiff > CHANNEL_TOLERANCE) {
                    different++;
                }
            }
        }
        double fraction = (double) different / total;
        assertTrue(fraction <= MAX_MISMATCH_FRACTION,
                "Editor frame differs from the golden in " + different + " pixels (" + fraction
                        + " > " + MAX_MISMATCH_FRACTION + ")");
    }
}

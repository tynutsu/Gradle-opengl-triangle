package ui;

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

import audio.AudioSettings;
import core.render.DesktopGlBackend;
import core.render.RenderBackend;
import input.ActionMap;
import input.HudPrompt;
import input.InputAction;
import input.KeyNameProviders;
import renderEngine.PbrRenderer;
import renderEngine.TestGlContext;
import renderEngine.UiRenderer;
import scene.CameraMode;
import scene.Scene;
import scene.SceneSerializer;
import video.VideoSettings;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glFinish;
import static org.lwjgl.opengl.GL11.glPixelStorei;
import static org.lwjgl.opengl.GL11.glReadPixels;

/**
 * Visual layer (ADR 0003): the Chapter 08 screens over the
 * game's triangle scene — menu, pause, settings and HUD —
 * at 720p and 1080p, compared against golden PNGs. The
 * 1080p captures use the same logical 1280×720 layout as
 * the 720p ones, at content scale 1.5 — exactly how Main
 * draws them. Regenerate deliberately with
 * {@code ./gradlew testVisual -DupdateGolden=true} and
 * review the image before committing it.
 *
 * <p>Point checks pin the layout independently of the
 * golden: a panel-background pixel inside each screen's
 * panel, the centre dot for the HUD, and a sky pixel
 * outside the panels.
 */
@Tag("visual")
public class UiGameVisualTest {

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

    private enum ScreenKind {
        MENU, PAUSE, SETTINGS, HUD
    }

    @Test
    void menuMatchesGoldenAt720p() throws Exception {
        capture(ScreenKind.MENU, 1280, 720, "golden-ui-menu-720p.png");
    }

    @Test
    void menuMatchesGoldenAt1080p() throws Exception {
        capture(ScreenKind.MENU, 1920, 1080, "golden-ui-menu-1080p.png");
    }

    @Test
    void pauseMatchesGoldenAt720p() throws Exception {
        capture(ScreenKind.PAUSE, 1280, 720, "golden-ui-pause-720p.png");
    }

    @Test
    void pauseMatchesGoldenAt1080p() throws Exception {
        capture(ScreenKind.PAUSE, 1920, 1080, "golden-ui-pause-1080p.png");
    }

    @Test
    void settingsMatchesGoldenAt720p() throws Exception {
        capture(ScreenKind.SETTINGS, 1280, 720, "golden-ui-settings-720p.png");
    }

    @Test
    void settingsMatchesGoldenAt1080p() throws Exception {
        capture(ScreenKind.SETTINGS, 1920, 1080, "golden-ui-settings-1080p.png");
    }

    @Test
    void hudMatchesGoldenAt720p() throws Exception {
        capture(ScreenKind.HUD, 1280, 720, "golden-ui-hud-720p.png");
    }

    @Test
    void hudMatchesGoldenAt1080p() throws Exception {
        capture(ScreenKind.HUD, 1920, 1080, "golden-ui-hud-1080p.png");
    }

    private void capture(ScreenKind kind, int fbWidth, int fbHeight, String goldenName)
            throws Exception {
        assumeTrue(glfwInitialised, "GLFW could not initialise (no display). "
                + "On headless Linux run the tests with xvfb-run.");
        // Main draws the game UI in logical pixels (1280×720)
        // and scales to the framebuffer — the 1080p golden
        // exercises that content scale (1.5).
        int logicalWidth = 1280;
        int logicalHeight = 720;
        float scale = (float) fbWidth / logicalWidth;
        String goldenResource = "/renderEngine/" + goldenName;
        Path goldenSourcePath = Paths.get("src/test/resources/renderEngine", goldenName);
        Path actualPath = Paths.get("build/test-screenshots",
                goldenName.replace("golden-", "actual-"));

        DesktopGlBackend backend = new DesktopGlBackend();
        RenderBackend.Context context =
                backend.createContext(fbWidth, fbHeight, "UiGameVisualTest", false);
        ByteBuffer frame;
        try {
            context.makeCurrent();
            Scene scene = new SceneSerializer().load(
                    Paths.get("assets", "scenes", "triangle.scene.json"));
            PbrRenderer renderer = new PbrRenderer(backend, Paths.get("assets"));
            renderer.preload(scene);
            renderer.render(scene, context);
            UiContext ui = new UiContext();
            ui.setTheme(Theme.load(Paths.get("assets", "ui", "theme.json")));
            ui.setContentScale(scale);
            UiRenderer uiRenderer = new UiRenderer(backend);
            ui.setTextMetrics(uiRenderer::textWidth);
            I18n i18n = new I18n();
            ui.beginFrame(UiInput.idle());
            switch (kind) {
                case MENU -> MainMenuScreen.build(ui, i18n, logicalWidth, logicalHeight);
                case PAUSE -> PauseScreen.build(ui, i18n, logicalWidth, logicalHeight);
                case SETTINGS -> {
                    SettingsScreen screen = new SettingsScreen();
                    SettingsScreen.Dependencies deps = new SettingsScreen.Dependencies(
                            new VideoSettings(), new AudioSettings(), null, null,
                            i18n, null, SettingsScreen.Callbacks.noOp());
                    screen.build(ui, deps, logicalWidth, logicalHeight, 1 / 60f);
                }
                case HUD -> {
                    GameSession session = new GameSession();
                    session.startLevel(0);
                    session.update(83.4f);
                    session.setBestTimeSeconds(65.2f);
                    session.setPromptAction(InputAction.INTERACT);
                    session.showMessage("Welcome back", 5);
                    ActionMap map = ActionMap.load(
                            Paths.get("config", "default-bindings.json"));
                    HudPrompt prompt = new HudPrompt(map, KeyNameProviders.qwerty());
                    Hud.build(ui, session, prompt, i18n, map,
                            KeyNameProviders.qwerty(), CameraMode.FIRST_PERSON,
                            logicalWidth, logicalHeight);
                }
            }
            UiDrawList drawList = ui.endFrame();
            uiRenderer.render(drawList, fbWidth, fbHeight);
            glFinish();

            glPixelStorei(GL_PACK_ALIGNMENT, 1);
            frame = BufferUtils.createByteBuffer(fbWidth * fbHeight * 4);
            glReadPixels(0, 0, fbWidth, fbHeight, GL_RGBA, GL_UNSIGNED_BYTE, frame);
            renderer.clear();
            uiRenderer.clear();
        } finally {
            context.close();
        }

        // Write the actual frame before the point checks, so a
        // failing point still leaves something to look at.
        BufferedImage actual = frameToImage(frame, fbWidth, fbHeight);
        Files.createDirectories(actualPath.getParent());
        ImageIO.write(actual, "png", actualPath.toFile());
        if (Boolean.getBoolean("updateGolden")) {
            Files.createDirectories(goldenSourcePath.getParent());
            ImageIO.write(actual, "png", goldenSourcePath.toFile());
            return;
        }

        checkLayoutPoints(kind, frame, fbWidth, fbHeight, scale);

        BufferedImage golden = readGoldenImage(goldenResource, goldenSourcePath, actualPath);
        compareToGolden(actual, golden, fbWidth, fbHeight);
    }

    /**
     * Layout points, in logical pixels scaled to the
     * framebuffer: a panel-background pixel inside each
     * screen's panel, the HUD centre dot, and a sky pixel
     * outside the panels.
     */
    private void checkLayoutPoints(ScreenKind kind, ByteBuffer frame,
                                   int fbWidth, int fbHeight, float scale) {
        int[] panelBg = new int[]{42, 45, 52, 255};
        // Points in the empty panel area below the buttons,
        // away from labels and glyphs: menu panel 380×320 at
        // (450, 200), pause panel 380×340 at (450, 190),
        // settings panel 660×640 at (310, 40) with Back/Apply
        // at y 648..672 and nothing between them.
        switch (kind) {
            case MENU -> assertClose(
                    pixelAt(frame, fbWidth, fbHeight, (int) (460 * scale), (int) (450 * scale)),
                    panelBg, "menu panel background");
            case PAUSE -> assertClose(
                    pixelAt(frame, fbWidth, fbHeight, (int) (460 * scale), (int) (450 * scale)),
                    panelBg, "pause panel background");
            case SETTINGS -> assertClose(
                    pixelAt(frame, fbWidth, fbHeight, (int) (700 * scale), (int) (660 * scale)),
                    panelBg, "settings panel background");
            case HUD -> {
                // The centre dot is a small near-white rect at
                // the middle of the screen.
                int[] dot = pixelAt(frame, fbWidth, fbHeight,
                        fbWidth / 2, fbHeight / 2);
                assertTrue(dot[0] > 200 && dot[1] > 200 && dot[2] > 200,
                        "HUD centre dot should be near-white, got "
                                + java.util.Arrays.toString(dot));
            }
        }
        // Sky outside the panels: the game's light procedural
        // sky, still bluish (blue above red) — not a panel colour.
        int[] sky = pixelAt(frame, fbWidth, fbHeight, (int) (10 * scale), (int) (10 * scale));
        assertTrue(sky[2] > sky[0] + 5,
                "sky should read bluish, got " + java.util.Arrays.toString(sky));
    }

    /** Pixel at (x, y-from-top) in framebuffer pixels. */
    private static int[] pixelAt(ByteBuffer frame, int width, int height, int x, int yFromTop) {
        int yFromBottom = height - 1 - yFromTop;
        int offset = (yFromBottom * width + x) * 4;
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
        try (var input = UiGameVisualTest.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Missing golden image " + sourcePath
                        + " — generate it with ./gradlew testVisual -DupdateGolden=true; "
                        + "the actual frame is at " + actualPath);
            }
            return ImageIO.read(input);
        }
    }

    private static void compareToGolden(BufferedImage actual, BufferedImage golden,
                                        int width, int height) {
        int different = 0;
        int total = width * height;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int a = actual.getRGB(x, y);
                int g = golden.getRGB(x, y);
                if (Math.abs(((a >> 16) & 0xFF) - ((g >> 16) & 0xFF)) > CHANNEL_TOLERANCE
                        || Math.abs(((a >> 8) & 0xFF) - ((g >> 8) & 0xFF)) > CHANNEL_TOLERANCE
                        || Math.abs((a & 0xFF) - (g & 0xFF)) > CHANNEL_TOLERANCE) {
                    different++;
                }
            }
        }
        double fraction = (double) different / total;
        assertTrue(fraction <= MAX_MISMATCH_FRACTION,
                "Golden mismatch: " + different + " of " + total + " pixels differ ("
                        + fraction + " > " + MAX_MISMATCH_FRACTION + ")");
    }
}

package editor;

import ui.minimal.UiRect;

/**
 * The editor's five-region layout (Chapter 04 §4.2a), modelled on
 * the Unreal editor: toolbar on top, content browser at the
 * bottom, outliner top-right, details bottom-right, viewport in
 * the centre. Panels are fixed in this layout in Phase 3, with
 * resizable splitters - a fixed layout that works beats a
 * dockable layout that crashes.
 *
 * <p>Pure layout math over window pixels (y-down): no GL, no
 * input, fully unit-testable. The editor owns one instance and
 * hands its regions to the renderer and the widgets each frame.
 */
public final class EditorLayout {

    /** Toolbar / menu bar height. */
    // 48, not 32: a panel's content starts below its 24px title
    // bar plus padding, so a 32px toolbar pushed the buttons out
    // of the toolbar and onto the viewport (seen in the first
    // editor golden, where they overlapped the overlay text).
    public static final float TOOLBAR_HEIGHT = 48;
    /** Default content-browser height. */
    public static final float DEFAULT_BROWSER_HEIGHT = 140;
    /** Default right-column (outliner + details) width. */
    public static final float DEFAULT_RIGHT_WIDTH = 280;
    /** Default details-panel height (the rest of the column is the outliner). */
    // 220: the Issue 12 details panel needs name + Transform
    // (5 rows) + a collapsed header or two + the Add row (~7
    // rows, 168px + title/padding); 200 spilled the Add row over
    // the browser below. The browser gives back 20px (140).
    public static final float DEFAULT_DETAILS_HEIGHT = 220;
    /** Splitter bar thickness, in pixels. */
    public static final float SPLITTER_THICKNESS = 8;
    /** Height of the status bar along the bottom, in pixels (2026-12-07 editor UI review). */
    public static final float STATUS_BAR_HEIGHT = 22;

    private static final float MIN_RIGHT_WIDTH = 160;
    private static final float MAX_RIGHT_WIDTH = 600;
    private static final float MIN_BROWSER_HEIGHT = 80;
    private static final float MAX_BROWSER_HEIGHT = 400;
    private static final float MIN_DETAILS_HEIGHT = 80;

    /** The five regions, plus the three splitter bars, plus the status bar, for one window size. */
    public record Regions(
            UiRect toolbar,
            UiRect viewport,
            UiRect outliner,
            UiRect details,
            UiRect browser,
            UiRect statusBar,
            UiRect verticalSplitter,
            UiRect outlinerDetailsSplitter,
            UiRect browserSplitter) {
    }

    private float rightWidth = DEFAULT_RIGHT_WIDTH;
    private float browserHeight = DEFAULT_BROWSER_HEIGHT;
    private float detailsHeight = DEFAULT_DETAILS_HEIGHT;

    /** Right-column width in pixels. */
    public float rightWidth() {
        return rightWidth;
    }

    /** Content-browser height in pixels. */
    public float browserHeight() {
        return browserHeight;
    }

    /** Details-panel height in pixels. */
    public float detailsHeight() {
        return detailsHeight;
    }

    /** Lays out the five regions for the given window size. */
    public Regions regions(float windowWidth, float windowHeight) {
        float right = Math.min(MAX_RIGHT_WIDTH, Math.max(MIN_RIGHT_WIDTH, rightWidth));
        float browser = Math.min(MAX_BROWSER_HEIGHT, Math.max(MIN_BROWSER_HEIGHT, browserHeight));
        float middleTop = TOOLBAR_HEIGHT;
        // The status bar owns the bottom 22 px; the browser
        // sits above it, so the middle row shrinks by the same.
        float middleBottom = Math.max(middleTop, windowHeight - browser - STATUS_BAR_HEIGHT);
        float middleHeight = Math.max(0, middleBottom - middleTop);
        float details = Math.min(detailsHeight, Math.max(MIN_DETAILS_HEIGHT, middleHeight - MIN_DETAILS_HEIGHT));
        if (middleHeight < 2 * MIN_DETAILS_HEIGHT) {
            details = middleHeight / 2;
        }
        float rightX = Math.max(0, windowWidth - right);
        float viewportWidth = Math.max(0, rightX - SPLITTER_THICKNESS);

        UiRect toolbar = new UiRect(0, 0, windowWidth, TOOLBAR_HEIGHT);
        UiRect browserRect = new UiRect(0, middleBottom, windowWidth, windowHeight - middleBottom - STATUS_BAR_HEIGHT);
        UiRect statusBar = new UiRect(0, windowHeight - STATUS_BAR_HEIGHT, windowWidth, STATUS_BAR_HEIGHT);
        UiRect viewport = new UiRect(0, middleTop, viewportWidth, middleHeight);
        UiRect outliner = new UiRect(rightX, middleTop, right, middleHeight - details - SPLITTER_THICKNESS);
        UiRect detailsRect = new UiRect(rightX, middleTop + middleHeight - details, right, details);
        UiRect verticalSplitter = new UiRect(rightX - SPLITTER_THICKNESS, middleTop,
                SPLITTER_THICKNESS, middleHeight);
        UiRect outlinerDetailsSplitter = new UiRect(rightX,
                middleTop + middleHeight - details - SPLITTER_THICKNESS,
                right, SPLITTER_THICKNESS);
        UiRect browserSplitter = new UiRect(0, middleBottom - SPLITTER_THICKNESS,
                windowWidth, SPLITTER_THICKNESS);
        return new Regions(toolbar, viewport, outliner, detailsRect, browserRect, statusBar,
                verticalSplitter, outlinerDetailsSplitter, browserSplitter);
    }

    /** The splitter bar under the mouse, if any: "vertical", "outliner-details" or "browser". */
    public String splitterAt(float mouseX, float mouseY, float windowWidth, float windowHeight) {
        Regions regions = regions(windowWidth, windowHeight);
        if (regions.verticalSplitter().contains(mouseX, mouseY)) {
            return "vertical";
        }
        if (regions.outlinerDetailsSplitter().contains(mouseX, mouseY)) {
            return "outliner-details";
        }
        if (regions.browserSplitter().contains(mouseX, mouseY)) {
            return "browser";
        }
        return null;
    }

    /**
     * Drags a splitter to the mouse position. The vertical
     * splitter resizes the right column, the outliner-details
     * splitter resizes the details panel, the browser splitter
     * resizes the content browser. All sizes clamp to their
     * minima and maxima, so a wild drag cannot collapse a region.
     */
    public void dragSplitter(String splitterId, float mouseX, float mouseY,
                             float windowWidth, float windowHeight) {
        switch (splitterId) {
            case "vertical" -> rightWidth = Math.min(MAX_RIGHT_WIDTH,
                    Math.max(MIN_RIGHT_WIDTH, windowWidth - mouseX));
            case "outliner-details" -> {
                Regions regions = regions(windowWidth, windowHeight);
                detailsHeight = Math.min(regions.outliner().height() + regions.details().height()
                                - MIN_DETAILS_HEIGHT,
                        Math.max(MIN_DETAILS_HEIGHT,
                                regions.details().bottom() - mouseY));
            }
            case "browser" -> browserHeight = Math.min(MAX_BROWSER_HEIGHT,
                    Math.max(MIN_BROWSER_HEIGHT, windowHeight - STATUS_BAR_HEIGHT - mouseY));
            default -> throw new IllegalArgumentException("Unknown splitter: " + splitterId);
        }
    }
}

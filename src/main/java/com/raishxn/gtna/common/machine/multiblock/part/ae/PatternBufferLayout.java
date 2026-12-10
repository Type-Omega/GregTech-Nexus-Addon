package com.raishxn.gtna.common.machine.multiblock.part.ae;

/**
 * Geometry of the pattern buffer UI, matching GTLAdditions' {@code MESuperPatternBufferPartMachine}
 * + {@code PaginationUIManager} + {@code MEPatternCatalystUIManager} layout 1:1.
 *
 * <p>
 * The main page is a compact {@code 178 x 136} 9x6 paginated pattern grid with an online indicator
 * and rename field at the top and {@code << / >>} page controls at the bottom. Middle-clicking any
 * pattern slot toggles the floating, draggable {@code 186 x 234} configuration popup docked beside
 * the main frame.
 */
final class PatternBufferLayout {

    private PatternBufferLayout() {}

    // ------------------------------------------------------------------------------------------
    // Main page: 1:1 GTLAdditions / PaginationUIManager (9x6 grid, 54 patterns/page)
    // ------------------------------------------------------------------------------------------

    static final int PATTERN_COLUMNS = 9;
    static final int PATTERN_ROWS = 6;
    static final int PATTERN_CELL = 18;
    static final int PATTERNS_PER_PAGE = PATTERN_COLUMNS * PATTERN_ROWS;

    static final int PAGE_WIDTH = Math.max(PATTERN_COLUMNS * PATTERN_CELL + 16, 106); // 178
    static final int PAGE_HEIGHT = PATTERN_ROWS * PATTERN_CELL + 36;                  // 144
    static final int PAGE_BOTTOM_MARGIN = 4;

    static final int PATTERN_HEADER_Y = 2;
    static final int RENAME_FIELD_X = PAGE_WIDTH - 78;                                // 100
    static final int RENAME_FIELD_Y = 2;
    static final int RENAME_FIELD_WIDTH = 70;
    static final int RENAME_FIELD_HEIGHT = 10;

    static final int PATTERN_GRID_X = 8;
    static final int PATTERN_GRID_Y = 16;

    static final int NAV_BUTTON_WIDTH = 30;
    static final int NAV_BUTTON_HEIGHT = 12;
    static final int NAV_LEFT_X = 8;
    static final int NAV_RIGHT_X = PAGE_WIDTH - 38;                                   // 140
    static final int NAV_ROW_Y = PATTERN_GRID_Y + PATTERN_ROWS * PATTERN_CELL + 4;    // 128

    static int rowsFor(int maxPatternCount) {
        return Math.max(1, Math.min(PATTERN_ROWS,
                (int) Math.ceil(Math.max(1, maxPatternCount) / (double) PATTERN_COLUMNS)));
    }

    static int pageHeightFor(int maxPatternCount) {
        return rowsFor(maxPatternCount) * PATTERN_CELL + 36;
    }

    static int navRowY(int rows) {
        return PATTERN_GRID_Y + rows * PATTERN_CELL + 4;
    }

    // ------------------------------------------------------------------------------------------
    // Floating draggable slot popup: 1:1 MEPatternCatalystUIManager recessed tray geometry
    // ------------------------------------------------------------------------------------------

    static final int POPUP_DOCK_X = PAGE_WIDTH + 4;                                   // 182
    static final int POPUP_DOCK_Y = 16;
    static final int POPUP_PAD_OUT = 8;
    static final int POPUP_PAD_IN = 4;
    static final int GHOST_SLOT = 18;
    static final int GHOST_ROW_WIDTH = PATTERN_COLUMNS * GHOST_SLOT;                // 162
    static final int TRAY_WIDTH = POPUP_PAD_IN * 2 + GHOST_ROW_WIDTH;                 // 170
    static final int TRAY_HEIGHT = POPUP_PAD_IN * 2 + GHOST_SLOT;                     // 26
    static final int POPUP_WIDTH = POPUP_PAD_OUT * 2 + TRAY_WIDTH;                    // 186
    static final int POPUP_INNER_X = POPUP_PAD_OUT;                                   // 8
    static final int POPUP_INNER_WIDTH = TRAY_WIDTH;                                  // 170

    static final int LABEL_HEIGHT = 9;
    static final int SMALL_BUTTON_HEIGHT = 13;
    static final int BUTTON_HEIGHT = 14;

    static final int POPUP_HEADER_Y = 6;
    static final int POPUP_HEADER_HEIGHT = 12;
    static final int POPUP_STATUS_Y = 20;
    static final int POPUP_ITEM_LABEL_Y = 32;
    static final int POPUP_ITEM_TRAY_Y = 42;
    static final int POPUP_FLUID_LABEL_Y = 71;
    static final int POPUP_FLUID_TRAY_Y = 81;
    static final int POPUP_CATALYST_ITEM_LABEL_Y = 110;
    static final int POPUP_CATALYST_ITEM_TRAY_Y = 120;
    static final int POPUP_CATALYST_FLUID_LABEL_Y = 149;
    static final int POPUP_CATALYST_FLUID_TRAY_Y = 159;
    static final int POPUP_CIRCUIT_ROW_Y = 190;
    static final int POPUP_CIRCUIT_ROW_HEIGHT = 18;
    static final int POPUP_MODE_BUTTON_Y = 212;
    static final int POPUP_HEIGHT = POPUP_MODE_BUTTON_Y + BUTTON_HEIGHT + POPUP_PAD_OUT; // 234

    // ------------------------------------------------------------------------------------------
    // Buffer Tools page (its own side tab, so it sizes itself)
    // ------------------------------------------------------------------------------------------

    static final int TOOLS_PAGE_WIDTH = 176;
    static final int TOOLS_PAGE_HEIGHT = 104;
    static final int TOOLS_INNER_X = 6;
    static final int TOOLS_INNER_WIDTH = 164;
    static final int TOOLS_CACHE_LABEL_Y = 4;
    static final int TOOLS_CLEAR_PATTERN_BUTTON_Y = 16;
    static final int TOOLS_CLEAR_MACHINE_BUTTON_Y = 33;
    static final int TOOLS_CIRCUIT_LABEL_Y = 52;
    static final int TOOLS_CIRCUIT_INPUT_Y = 64;
    static final int TOOLS_SKIP_TOGGLE_X = 60;
    static final int TOOLS_SKIP_TOGGLE_WIDTH = 110;
    static final int TOOLS_ACTION_BUTTON_Y = 82;
    static final int TOOLS_ACTION_BUTTON_WIDTH = 80;
    static final int TOOLS_REMOVE_BUTTON_X = 90;
    static final int TOOLS_CONTENT_BOTTOM = TOOLS_ACTION_BUTTON_Y + SMALL_BUTTON_HEIGHT;
    static final int TOOLS_WIDE_BUTTON_WIDTH = TOOLS_INNER_WIDTH;

    private static final String[] POPUP_ROW_NAMES = {
            "header", "status",
            "item label", "item tray",
            "fluid label", "fluid tray",
            "catalyst item label", "catalyst item tray",
            "catalyst fluid label", "catalyst fluid tray",
            "circuit row", "mode button" };

    private static final int[] POPUP_ROW_Y = {
            POPUP_HEADER_Y, POPUP_STATUS_Y,
            POPUP_ITEM_LABEL_Y, POPUP_ITEM_TRAY_Y,
            POPUP_FLUID_LABEL_Y, POPUP_FLUID_TRAY_Y,
            POPUP_CATALYST_ITEM_LABEL_Y, POPUP_CATALYST_ITEM_TRAY_Y,
            POPUP_CATALYST_FLUID_LABEL_Y, POPUP_CATALYST_FLUID_TRAY_Y,
            POPUP_CIRCUIT_ROW_Y, POPUP_MODE_BUTTON_Y };

    private static final int[] POPUP_ROW_HEIGHT = {
            POPUP_HEADER_HEIGHT, LABEL_HEIGHT,
            LABEL_HEIGHT, TRAY_HEIGHT,
            LABEL_HEIGHT, TRAY_HEIGHT,
            LABEL_HEIGHT, TRAY_HEIGHT,
            LABEL_HEIGHT, TRAY_HEIGHT,
            POPUP_CIRCUIT_ROW_HEIGHT, BUTTON_HEIGHT };

    /**
     * @return an empty string when the plan fits the main page, popup, and tools page; otherwise
     *         the first problem found.
     */
    static String describeViolation() {
        if (PATTERN_GRID_X + GHOST_ROW_WIDTH + 8 != PAGE_WIDTH) {
            return "pattern grid and horizontal margins do not match PAGE_WIDTH";
        }
        if (RENAME_FIELD_X + RENAME_FIELD_WIDTH + 8 > PAGE_WIDTH) {
            return "rename field runs past the right edge of the main page";
        }
        if (NAV_LEFT_X + NAV_BUTTON_WIDTH > NAV_RIGHT_X) {
            return "page navigation buttons overlap";
        }
        if (NAV_RIGHT_X + NAV_BUTTON_WIDTH + 8 > PAGE_WIDTH) {
            return "page navigation buttons run past the right edge of the main page";
        }
        if (NAV_ROW_Y + NAV_BUTTON_HEIGHT > PAGE_HEIGHT) {
            return "page navigation row runs past PAGE_HEIGHT";
        }
        if (POPUP_INNER_X + TRAY_WIDTH + POPUP_PAD_OUT != POPUP_WIDTH) {
            return "popup tray width and margins do not match POPUP_WIDTH";
        }
        int previousBottom = 0;
        for (int i = 0; i < POPUP_ROW_Y.length; i++) {
            int y = POPUP_ROW_Y[i];
            int height = POPUP_ROW_HEIGHT[i];
            if (y < previousBottom) {
                return "popup row '" + POPUP_ROW_NAMES[i] + "' starts at " + y + " before " + previousBottom;
            }
            previousBottom = y + height;
        }
        if (previousBottom + POPUP_PAD_OUT != POPUP_HEIGHT) {
            return "POPUP_HEIGHT is " + POPUP_HEIGHT + " but rows end at " + previousBottom;
        }
        if (TOOLS_INNER_X + TOOLS_WIDE_BUTTON_WIDTH + TOOLS_INNER_X != TOOLS_PAGE_WIDTH) {
            return "the tools inner width and its margins do not fill the tools page";
        }
        if (TOOLS_SKIP_TOGGLE_X + TOOLS_SKIP_TOGGLE_WIDTH + TOOLS_INNER_X > TOOLS_PAGE_WIDTH) {
            return "the tools skip-existing toggle runs past the tools page";
        }
        if (TOOLS_REMOVE_BUTTON_X + TOOLS_ACTION_BUTTON_WIDTH != TOOLS_INNER_X + TOOLS_INNER_WIDTH) {
            return "the tools action buttons do not fill the inner width";
        }
        if (TOOLS_CONTENT_BOTTOM + PAGE_BOTTOM_MARGIN > TOOLS_PAGE_HEIGHT) {
            return "the tools page content runs past its own bottom edge";
        }
        return "";
    }
}

package com.raishxn.gtna.common.machine.multiblock.part.ae;

/**
 * Regression guard for the 1:1 GTLAdditions pattern buffer page + floating popup geometry.
 *
 * <p>
 * GTLCore-style: {@code main()} plus asserts, no JUnit, no Minecraft on the classpath.
 */
public final class PatternBufferLayoutTest {

    private static final int BORDER = 4;
    private static final int PLAYER_INVENTORY_HEIGHT = 86;
    private static final int LOGICAL_SCREEN_HEIGHT = 1080 / 3;

    private PatternBufferLayoutTest() {}

    public static void main(String[] args) {
        checkPlanFits();
        checkMainGridGeometry();
        checkPopupTraysFit();
        checkFitsTheSmallestSupportedScreen();
        System.out.println("[PatternBufferLayoutTest] all cases passed");
    }

    private static void checkPlanFits() {
        String violation = PatternBufferLayout.describeViolation();
        check(violation.isEmpty(), "pattern buffer layout does not fit: " + violation);
    }

    private static void checkMainGridGeometry() {
        check(PatternBufferLayout.PAGE_WIDTH == 178,
                "expected 178 px main page width, got " + PatternBufferLayout.PAGE_WIDTH);
        check(PatternBufferLayout.PAGE_HEIGHT == 144,
                "expected 144 px main page height, got " + PatternBufferLayout.PAGE_HEIGHT);
        check(PatternBufferLayout.PATTERNS_PER_PAGE == 54,
                "expected 54 patterns per page (9x6), got " + PatternBufferLayout.PATTERNS_PER_PAGE);
    }

    private static void checkPopupTraysFit() {
        check(PatternBufferLayout.GHOST_ROW_WIDTH ==
                PatternBufferLayout.PATTERN_COLUMNS * PatternBufferLayout.PATTERN_CELL,
                "ghost rows do not match 9 pattern columns");
        check(PatternBufferLayout.TRAY_WIDTH <= PatternBufferLayout.POPUP_INNER_WIDTH,
                "tray width exceeds popup inner width");
        check(PatternBufferLayout.POPUP_DOCK_X >= PatternBufferLayout.PAGE_WIDTH,
                "floating popup overlaps main pattern grid");
    }

    private static void checkFitsTheSmallestSupportedScreen() {
        int mainTotal = PatternBufferLayout.PAGE_HEIGHT + 2 * BORDER + PLAYER_INVENTORY_HEIGHT;
        check(mainTotal <= LOGICAL_SCREEN_HEIGHT,
                "main buffer GUI is " + mainTotal + " px tall, exceeding " + LOGICAL_SCREEN_HEIGHT + " px");
        check(PatternBufferLayout.POPUP_HEIGHT <= LOGICAL_SCREEN_HEIGHT,
                "floating popup is " + PatternBufferLayout.POPUP_HEIGHT + " px tall, exceeding " +
                        LOGICAL_SCREEN_HEIGHT + " px");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("[PatternBufferLayoutTest] " + message);
        }
    }
}

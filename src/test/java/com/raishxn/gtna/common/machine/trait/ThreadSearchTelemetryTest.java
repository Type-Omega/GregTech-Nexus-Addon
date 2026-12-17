package com.raishxn.gtna.common.machine.trait;

/**
 * Pure-Java unit test for {@link ThreadSearchTelemetry} (GTNA uses {@code main()} + asserts).
 */
public final class ThreadSearchTelemetryTest {

    private ThreadSearchTelemetryTest() {}

    public static void main(String[] args) {
        try {
            disabledTelemetryRecordsNothing();
            enabledTelemetryTracksBucketsAndReset();
        } finally {
            ThreadSearchTelemetry.setEnabledForTest(false);
            ThreadSearchTelemetry.reset();
        }
    }

    private static void disabledTelemetryRecordsNothing() {
        ThreadSearchTelemetry.setEnabledForTest(false);
        ThreadSearchTelemetry.reset();

        ThreadSearchTelemetry.recordCall(3, 1, 2, 5);
        var snap = ThreadSearchTelemetry.snapshot();
        assertEq(0, snap.calls(), "disabled calls");
        assertEq(0, snap.bufferHits(), "disabled bufferHits");
        assertEq(0, snap.maxCandidates(), "disabled maxCandidates");
    }

    private static void enabledTelemetryTracksBucketsAndReset() {
        ThreadSearchTelemetry.setEnabledForTest(true);
        ThreadSearchTelemetry.reset();

        ThreadSearchTelemetry.recordCall(0, 1, 0, 0);
        ThreadSearchTelemetry.recordCall(2, 1, 1, 3);
        ThreadSearchTelemetry.recordCall(5, 2, 4, 9);
        ThreadSearchTelemetry.recordCall(10, 2, 10, 20);

        var snap = ThreadSearchTelemetry.snapshot();
        assertEq(4, snap.calls(), "calls");
        assertEq(17, snap.bufferHits(), "bufferHits");
        assertEq(6, snap.fallbackSearches(), "fallbackSearches");
        assertEq(15, snap.fallbackFound(), "fallbackFound");
        assertEq(20, snap.maxCandidates(), "maxCandidates");
        assertEq(1, snap.size0(), "size0");
        assertEq(1, snap.size1to4(), "size1to4");
        assertEq(1, snap.size5to16(), "size5to16");
        assertEq(1, snap.size17Plus(), "size17Plus");

        ThreadSearchTelemetry.reset();
        assertEq(0, ThreadSearchTelemetry.snapshot().calls(), "reset calls");
    }

    private static void assertEq(long expected, long actual, String label) {
        if (expected != actual) {
            throw new AssertionError(label + ": expected " + expected + " but got " + actual);
        }
    }
}

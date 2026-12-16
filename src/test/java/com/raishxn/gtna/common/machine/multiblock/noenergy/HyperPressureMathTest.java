package com.raishxn.gtna.common.machine.multiblock.noenergy;

/** Unit tests for {@link HyperPressureMath} (GTLCore-style {@code main()} + {@code assert}, no JUnit). */
public final class HyperPressureMathTest {

    private HyperPressureMathTest() {}

    public static void main(String[] args) {
        ambientAndLowPressureKeepBaselineOutput();
        sweetSpotReachesRankineBoostAndHighRedstone();
        blowOffAndRuptureTransitionsBehaveCleanly();
        System.out.println("HyperPressureMathTest: ALL PASSED");
    }

    private static void ambientAndLowPressureKeepBaselineOutput() {
        assertClose(1.0, HyperPressureMath.outputMultiplier(HyperPressureMath.P_AMBIENT));
        assertClose(1.0, HyperPressureMath.outputMultiplier(14.9));
        assertClose(1.0, HyperPressureMath.durationMultiplier(14.9));
        assert HyperPressureMath.redstoneSignal(HyperPressureMath.P_AMBIENT) == 0;
    }

    private static void sweetSpotReachesRankineBoostAndHighRedstone() {
        double out = HyperPressureMath.outputMultiplier(27.0);
        double dur = HyperPressureMath.durationMultiplier(28.0);
        assert out > 3.5 && out <= HyperPressureMath.MAX_OUTPUT_BOOST : "sweet spot output=" + out;
        assertClose(HyperPressureMath.MIN_DURATION_FACTOR, dur);
        assert HyperPressureMath.redstoneSignal(28.0) == 14;
        assert HyperPressureMath.redstoneSignal(30.0) == 15;
    }

    private static void blowOffAndRuptureTransitionsBehaveCleanly() {
        var blow = HyperPressureMath.stepSecond(30.0, true, true, false);
        assert blow.blowOff();
        assert !blow.ruptured();
        assert blow.pressureMPa() > 30.0 && blow.pressureMPa() < 31.0;

        var rupture = HyperPressureMath.stepSecond(34.8, true, true, false);
        assert rupture.ruptured();
        assertClose(HyperPressureMath.P_AMBIENT, rupture.pressureMPa());

        var vented = HyperPressureMath.stepSecond(28.0, false, true, true);
        assert !vented.ruptured();
        assert vented.pressureMPa() < 26.0;
    }

    private static void assertClose(double expected, double actual) {
        assert Math.abs(expected - actual) < 1e-6 : "expected=" + expected + " actual=" + actual;
    }
}

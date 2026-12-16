package com.raishxn.gtna.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNAMachines;
import com.raishxn.gtna.common.machine.multiblock.noenergy.HyperPressureMath;
import com.raishxn.gtna.common.machine.multiblock.noenergy.HyperPressureReactor;

/** GameTests for {@link HyperPressureReactor} thermodynamics, Redstone telemetry, and rupture safety. */
@GameTestHolder(GTNACORE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HyperPressureGameTests {

    private HyperPressureGameTests() {}

    @GameTest(template = "empty_16", timeoutTicks = 40)
    public static void hyper_pressure_reactor_forms_and_boosts(GameTestHelper helper) {
        var ctrl = GTNAOriginalsGameTests.build(helper, GTNAMachines.COMPACT_HYPER_PRESSURE_REACTOR, 1);
        helper.assertTrue(ctrl instanceof HyperPressureReactor, "controller is HyperPressureReactor");
        var reactor = (HyperPressureReactor) ctrl;
        if (reactor.getPattern().checkPatternAt(reactor.getMultiblockState(), false)) {
            reactor.onStructureFormed();
        }
        helper.assertTrue(reactor.isFormed(), "compact_hyper_pressure_reactor must form");

        reactor.setPressureMPa(27.0);
        helper.assertTrue(reactor.getOutputSignal(null) == 13, "redstone signal at 27 MPa must be 13");
        helper.assertTrue(HyperPressureMath.outputMultiplier(reactor.getPressureMPa()) > 3.5,
                "Rankine boost in sweet spot must exceed 3.5x");
        helper.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 40)
    public static void hyper_pressure_reactor_ruptures_cleanly_at_limit(GameTestHelper helper) {
        var ctrl = GTNAOriginalsGameTests.build(helper, GTNAMachines.COMPACT_HYPER_PRESSURE_REACTOR, 1);
        var reactor = (HyperPressureReactor) ctrl;
        if (reactor.getPattern().checkPatternAt(reactor.getMultiblockState(), false)) {
            reactor.onStructureFormed();
        }
        helper.assertTrue(reactor.isFormed(), "compact_hyper_pressure_reactor must form");

        reactor.setPressureMPa(34.8);
        var step = HyperPressureMath.stepSecond(reactor.getPressureMPa(), true, true, false);
        helper.assertTrue(step.ruptured(), "34.8 MPa + active compact step must trigger rupture");
        helper.assertTrue(Math.abs(step.pressureMPa() - HyperPressureMath.P_AMBIENT) < 1e-6,
                "rupture must reset pressure to ambient");
        helper.succeed();
    }
}

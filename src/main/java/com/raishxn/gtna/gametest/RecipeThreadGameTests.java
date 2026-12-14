package com.raishxn.gtna.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.data.GTNAMachines;
import com.raishxn.gtna.common.machine.multiblock.electric.UniversalFactoryMachine;
import com.raishxn.gtna.config.GTNABalance;

/** Recipe threads: caps, thread hatch and the threaded recipe logic. */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class RecipeThreadGameTests {

    private static final String TEMPLATE = "empty_12";

    private RecipeThreadGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void universalFactoryThreadCapLimitsThreads(GameTestHelper helper) {
        if (GTNAMachines.UNIVERSAL_FACTORY == null) {
            helper.fail("universal_factory must be enabled");
            return;
        }
        var balance = GTNABalance.getUniversalFactory();
        int previous = balance.maxThreads;
        try {
            BlockPos controllerPos = new BlockPos(8, 8, 8);
            GTNAMachineGameTests.clearArea(helper, controllerPos);
            UniversalFactoryMachine controller = GTNAMachineGameTests.buildUniversalFactory(helper, controllerPos,
                    true);
            helper.assertTrue(controller != null, "universal_factory controller must exist");
            controller.onStructureFormed();

            balance.maxThreads = 0;
            int uncapped = controller.getRecipeLogic().getMaxThreads();
            helper.assertTrue(uncapped > 4,
                    "without a cap the LEGACY Universal Factory must give more than 4 threads, got " + uncapped);

            balance.maxThreads = 4;
            int capped = controller.getRecipeLogic().getMaxThreads();
            helper.assertTrue(capped == 4, "maxThreads = 4 must cap the Universal Factory at 4 threads, got " + capped);
            helper.assertTrue(balance.capThreads(2) == 2, "the cap must not raise a lower thread count");
        } finally {
            balance.maxThreads = previous;
        }
        helper.succeed();
    }
}

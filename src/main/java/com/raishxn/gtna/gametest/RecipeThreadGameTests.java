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

    /** An idle machine with free threads must not search for recipes every tick. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void idleThreadsBackOffRecipeSearch(GameTestHelper helper) {
        if (GTNAMachines.UNIVERSAL_FACTORY == null) {
            helper.fail("universal_factory must be enabled");
            return;
        }
        BlockPos controllerPos = new BlockPos(8, 8, 8);
        GTNAMachineGameTests.clearArea(helper, controllerPos);
        UniversalFactoryMachine controller = GTNAMachineGameTests.buildUniversalFactory(helper, controllerPos, true);
        helper.assertTrue(controller != null, "universal_factory controller must exist");
        controller.onStructureFormed();
        var logic = controller.getRecipeLogic();
        helper.assertTrue(logic.getMaxThreads() > 1, "the test needs free threads");

        int ticks = 400;
        long before = logic.getSearchCount();
        long start = System.nanoTime();
        for (int i = 0; i < ticks; i++) logic.serverTick();
        long nanos = System.nanoTime() - start;
        long searches = logic.getSearchCount() - before;
        com.raishxn.gtna.GTNACORE.LOGGER.info("idle thread search: " + searches + " searches in " + ticks + " ticks, " +
                nanos / 1000 + " us");
        // EN: without the throttle every tick searched (400); backoff caps it near ticks / 40 plus the ramp.
        // PT: sem o limitador cada tick buscava (400); o recuo deixa perto de ticks / 40 mais a rampa.
        // ZH: 没有节流时每个 tick 都搜索（400 次）；退避后约为 ticks / 40 加上爬升阶段。
        helper.assertTrue(searches <= ticks / 40 + 8, "idle machine searched " + searches + " times in " + ticks);

        long beforeChange = logic.getSearchCount();
        logic.updateTickSubscription();
        logic.serverTick();
        helper.assertTrue(logic.getSearchCount() == beforeChange + 1,
                "an input change must trigger a search on the next tick");
        helper.succeed();
    }
}

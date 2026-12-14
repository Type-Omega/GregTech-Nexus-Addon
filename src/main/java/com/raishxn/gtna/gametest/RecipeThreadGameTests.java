package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.data.GTNAMachines;
import com.raishxn.gtna.common.data.GTNAMachines2;
import com.raishxn.gtna.common.data.GTNAMegaMachines;
import com.raishxn.gtna.common.machine.multiblock.electric.PCBFactoryMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.UniversalFactoryMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.WorkableElectricMultipleRecipesMachine;
import com.raishxn.gtna.common.machine.trait.GTNAMultipleRecipesLogic;
import com.raishxn.gtna.config.GTNABalance;
import com.raishxn.gtna.integration.jade.provider.GTNAMultipleRecipesProvider;
import com.raishxn.gtna.utils.GTNARecipeUtils;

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

    /** Threads run recipes through the machine's own modifier, which must build a valid recipe. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void threadsUseTheMachineRecipeModifier(GameTestHelper helper) {
        if (GTNAMachines2.DURATION_TESTER == null) {
            helper.fail("duration_tester must be enabled");
            return;
        }
        BlockPos controllerPos = new BlockPos(8, 2, 8);
        GTNAMachineGameTests.clearArea(helper, controllerPos);
        GTNAMachineGameTests.buildDurationTester(helper, controllerPos);
        if (!(GTNAMachineGameTests.metaMachineAt(helper,
                controllerPos) instanceof WorkableElectricMultipleRecipesMachine controller)) {
            helper.fail("duration_tester must be a WorkableElectricMultipleRecipesMachine");
            return;
        }
        helper.assertTrue(controller.getPattern().checkPatternAt(controller.getMultiblockState(), false),
                "duration_tester must form");
        controller.onStructureFormed();
        GTRecipe recipe = GTRecipeTypes.ASSEMBLER_RECIPES.recipeBuilder("thread_modifier_probe")
                .EUt(GTValues.VA[GTValues.LV]).duration(400).buildRawRecipe();

        GTRecipe viaModifier = controller.getRecipeModifier().applyModifier(controller, recipe);
        helper.assertTrue(viaModifier != null, "the machine modifier must accept an LV recipe on an EV machine");
        helper.assertTrue(viaModifier.duration < recipe.duration, "an EV machine must overclock an LV recipe");

        GTRecipe viaThread = controller.getRecipeLogic().prepareForThread(recipe);
        helper.assertTrue(viaThread != null, "a thread must accept the same recipe");
        helper.assertTrue(viaThread.duration == viaModifier.duration,
                "a thread must use the machine modifier: thread " + viaThread.duration + " ticks, modifier " +
                        viaModifier.duration);
        helper.succeed();
    }

    /** The PCB Factory tier cap lives in its modifier; threads must not bypass it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void pcbFactoryTierCapRejectsRecipe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, GTNAMegaMachines.PCB_FACTORY.getBlock());
        if (!(GTNAMachineGameTests.metaMachineAt(helper, pos) instanceof PCBFactoryMachine pcb)) {
            helper.fail("pcb_factory controller did not instantiate");
            return;
        }
        GTRecipe tooHigh = GTRecipeTypes.ASSEMBLER_RECIPES.recipeBuilder("pcb_tier_probe")
                .EUt(PCBFactoryMachine.maxEUt(pcb.getMachineTier()) * 4).duration(20).buildRawRecipe();
        helper.assertTrue(pcb.getRecipeModifier().getModifier(pcb, tooHigh) == null ||
                pcb.getRecipeModifier().getModifier(pcb, tooHigh).apply(tooHigh) == null,
                "a recipe above the PCB tier cap must be cancelled by the machine modifier");
        helper.assertTrue(pcb.getRecipeLogic().prepareForThread(tooHigh) == null,
                "a thread must not run a recipe above the PCB tier cap");
        helper.succeed();
    }

    /** A new thread must not start when the summed EU/t of all threads would exceed the energy input. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void threadsStayWithinEnergyInput(GameTestHelper helper) {
        if (GTNAMachines2.DURATION_TESTER == null) {
            helper.fail("duration_tester must be enabled");
            return;
        }
        BlockPos controllerPos = new BlockPos(8, 2, 8);
        GTNAMachineGameTests.clearArea(helper, controllerPos);
        GTNAMachineGameTests.buildDurationTester(helper, controllerPos);
        if (!(GTNAMachineGameTests.metaMachineAt(helper,
                controllerPos) instanceof WorkableElectricMultipleRecipesMachine controller)) {
            helper.fail("duration_tester must be a WorkableElectricMultipleRecipesMachine");
            return;
        }
        helper.assertTrue(controller.getPattern().checkPatternAt(controller.getMultiblockState(), false),
                "duration_tester must form");
        controller.onStructureFormed();
        var container = controller.getEnergyContainer();
        long budget = container.getInputVoltage() * container.getInputAmperage();
        helper.assertTrue(budget > 0, "duration_tester needs an energy input");
        var logic = controller.getRecipeLogic();

        GTRecipe half = GTRecipeTypes.ASSEMBLER_RECIPES.recipeBuilder("thread_energy_half")
                .EUt(budget / 2).duration(100).buildRawRecipe();
        helper.assertTrue(logic.fitsEnergyBudget(half), "one thread at half the input must fit");
        logic.getActiveRecipes().add(new GTNARecipeUtils.ActiveRecipe(half, 100, null));
        helper.assertTrue(logic.fitsEnergyBudget(half), "two threads at half the input each must fit");
        logic.getActiveRecipes().add(new GTNARecipeUtils.ActiveRecipe(half, 100, null));
        helper.assertTrue(!logic.fitsEnergyBudget(half), "a third half-input thread must not fit");
        logic.getActiveRecipes().clear();
        helper.succeed();
    }

    /** A thread that cannot progress reports why, and the machine counts it as waiting. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void waitingThreadReportsReason(GameTestHelper helper) {
        if (GTNAMachines2.DURATION_TESTER == null) {
            helper.fail("duration_tester must be enabled");
            return;
        }
        BlockPos controllerPos = new BlockPos(8, 2, 8);
        GTNAMachineGameTests.clearArea(helper, controllerPos);
        GTNAMachineGameTests.buildDurationTester(helper, controllerPos);
        if (!(GTNAMachineGameTests.metaMachineAt(helper,
                controllerPos) instanceof WorkableElectricMultipleRecipesMachine controller)) {
            helper.fail("duration_tester must be a WorkableElectricMultipleRecipesMachine");
            return;
        }
        helper.assertTrue(controller.getPattern().checkPatternAt(controller.getMultiblockState(), false),
                "duration_tester must form");
        controller.onStructureFormed();
        var logic = controller.getRecipeLogic();
        // EN: the energy hatch is empty, so a recipe that draws EU every tick cannot progress.
        // PT: o hatch de energia está vazio, então uma receita que consome EU por tick não avança.
        // ZH: 能源仓为空，因此每 tick 消耗 EU 的配方无法推进。
        GTRecipe needsEnergy = GTRecipeTypes.ASSEMBLER_RECIPES.recipeBuilder("thread_wait_probe")
                .EUt(GTValues.VA[GTValues.LV]).duration(100).buildRawRecipe();
        logic.getActiveRecipes().add(new GTNARecipeUtils.ActiveRecipe(needsEnergy, 100, null));
        logic.serverTick();
        helper.assertTrue(logic.getWaitingThreadCount() == 1,
                "the thread without energy must be waiting, got " + logic.getWaitingThreadCount());
        helper.assertTrue(logic.isWaiting(), "a machine whose only thread waits must be in the waiting state");
        String reason = logic.getFancyTooltip().toString();
        helper.assertTrue(!reason.contains("insufficient_input"),
                "the waiting reason must not be the missing key gtceu.recipe_logic.insufficient_input");
        var jade = new net.minecraft.nbt.CompoundTag();
        GTNAMultipleRecipesProvider.writeThreads(jade, logic);
        helper.assertTrue(jade.getInt("ActiveCount") == 1 && jade.contains("T0W"),
                "Jade must receive the waiting thread and its reason, got " + jade);
        logic.getActiveRecipes().clear();
        helper.succeed();
    }

    /** Running threads survive a save and load, including saves from before the format key existed. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void threadsSurviveSaveAndLoad(GameTestHelper helper) {
        if (GTNAMachines2.DURATION_TESTER == null) {
            helper.fail("duration_tester must be enabled");
            return;
        }
        BlockPos controllerPos = new BlockPos(8, 2, 8);
        GTNAMachineGameTests.clearArea(helper, controllerPos);
        GTNAMachineGameTests.buildDurationTester(helper, controllerPos);
        if (!(GTNAMachineGameTests.metaMachineAt(helper,
                controllerPos) instanceof WorkableElectricMultipleRecipesMachine controller)) {
            helper.fail("duration_tester must be a WorkableElectricMultipleRecipesMachine");
            return;
        }
        var logic = controller.getRecipeLogic();
        GTRecipe recipe = helper.getLevel().getRecipeManager().getAllRecipesFor(GTRecipeTypes.ASSEMBLER_RECIPES)
                .stream()
                .findFirst().orElse(null);
        helper.assertTrue(recipe != null, "an assembler recipe must be loaded");
        logic.getActiveRecipes().add(new GTNARecipeUtils.ActiveRecipe(recipe, 7, recipe.duration + 10, null));

        var tag = new net.minecraft.nbt.CompoundTag();
        logic.saveCustomPersistedData(tag, false);
        helper.assertTrue(
                tag.getInt("ThreadsFormat") ==
                        com.raishxn.gtna.common.machine.trait.GTNAMultipleRecipesLogic.THREADS_FORMAT,
                "the save must carry the threads format");

        logic.getActiveRecipes().clear();
        logic.loadCustomPersistedData(tag);
        helper.assertTrue(logic.getActiveRecipes().size() == 1 && logic.getActiveRecipes().get(0).progress == 7,
                "the running thread and its progress must load back");

        tag.remove("ThreadsFormat");
        logic.getActiveRecipes().clear();
        logic.loadCustomPersistedData(tag);
        helper.assertTrue(logic.getActiveRecipes().size() == 1, "a save without the format key must still load");
        logic.getActiveRecipes().clear();
        helper.succeed();
    }

    /** A GTCEu Electric Blast Furnace without a Thread Hatch keeps GTCEu's single-recipe behaviour. */
    @GameTest(template = "empty_16", timeoutTicks = 1200)
    public static void gtceuMultiblockWithoutThreadHatchRunsOneRecipe(GameTestHelper helper) {
        var rig = GTNAMultiblockRig.build(helper, GTMultiMachines.ELECTRIC_BLAST_FURNACE);
        rig.placeIo(GTBlocks.CASING_INVAR_HEATPROOF.get(), 1, 1, 0, 0, false, false);
        rig.form();
        var logic = ((WorkableElectricMultiblockMachine) rig.controller).getRecipeLogic();
        helper.assertTrue(logic instanceof GTNAMultipleRecipesLogic multi && multi.isGtceuSingleThread(),
                "a plain GTCEu electric multiblock must get the GTCEu-compatible thread logic, got " + logic);
        helper.assertTrue(((GTNAMultipleRecipesLogic) logic).getMaxThreads() == 1,
                "without a Thread Hatch the EBF must have one thread");
        var recipe = rig.pickRecipe(GTRecipeTypes.BLAST_RECIPES, 4, GTNAMultiblockRig.TRITANIUM_COIL_K);
        helper.assertTrue(recipe != null, "the rig must find an EBF recipe it can feed");
        rig.feed(recipe, 4);
        helper.assertTrue(rig.start(40), "the EBF must start a recipe: " + rig.status());
        rig.tick(5);
        helper.assertTrue(rig.peakActive == 1, "without a Thread Hatch only one recipe may run, saw " + rig.peakActive);
        helper.succeed();
    }

    /** The same EBF with a UV Thread Hatch runs several recipes at once. */
    @GameTest(template = "empty_16", timeoutTicks = 1200)
    public static void gtceuMultiblockWithThreadHatchRunsThreads(GameTestHelper helper) {
        var rig = GTNAMultiblockRig.build(helper, GTMultiMachines.ELECTRIC_BLAST_FURNACE);
        rig.placeIo(GTBlocks.CASING_INVAR_HEATPROOF.get(), 1, 1, 0, 0, false, false);
        // EN: the EBF needs 9 casings, so the hatch replaces the preview's fluid output hatch instead of a casing.
        // PT: o EBF exige 9 casings, então o hatch substitui o hatch de saída de fluido da prévia, não um casing.
        // ZH: EBF 需要 9 个机壳，因此线程仓替换预览中的流体输出仓，而不是机壳。
        helper.assertTrue(rig.swapFluidOutForThreadHatch(), "the EBF preview must have a fluid output hatch");
        rig.form();
        var logic = (GTNAMultipleRecipesLogic) ((WorkableElectricMultiblockMachine) rig.controller).getRecipeLogic();
        helper.assertTrue(logic.getMaxThreads() == 4,
                "a UV Thread Hatch must give the EBF 4 threads, got " + logic.getMaxThreads());
        // EN: GTCEu turns overclock below one tick into parallels, so one thread can eat several input sets; feed
        // enough sets that more than one thread finds inputs.
        // PT: o GTCEu transforma overclock abaixo de um tick em paralelos, então uma thread pode consumir vários
        // conjuntos; alimentar conjuntos suficientes para mais de uma thread achar entrada.
        // ZH: GTCEu 会把低于一 tick 的超频转为并行，一个线程可能吃掉多组输入；因此投入足够多组，使多个线程都能取到输入。
        var recipe = rig.pickRecipe(GTRecipeTypes.BLAST_RECIPES, 32, GTNAMultiblockRig.TRITANIUM_COIL_K);
        helper.assertTrue(recipe != null, "the rig must find an EBF recipe it can feed");
        rig.feed(recipe, 32);
        helper.assertTrue(rig.start(40), "the EBF must start a recipe: " + rig.status());
        rig.tick(5);
        helper.assertTrue(rig.peakActive > 1, "with a Thread Hatch the EBF must run more than one recipe, saw " +
                rig.peakActive + " (" + rig.status() + ")");
        helper.succeed();
    }
}

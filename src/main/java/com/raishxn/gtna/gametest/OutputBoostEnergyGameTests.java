package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.pattern.MultiblockState;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNAMachines2;
import com.raishxn.gtna.common.machine.multiblock.electric.WorkableElectricMultipleRecipesMachine;
import com.raishxn.gtna.common.machine.multiblock.part.OutputBoostHatchPartMachine;
import com.raishxn.gtna.config.GTNABalance;
import com.raishxn.gtna.utils.GTNASpecialPartUtil;

/** Output Boost energy cost: a boosted recipe pays EU/t times the boost when the config turns it on. */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class OutputBoostEnergyGameTests {

    private static final String TEMPLATE = "empty_12";

    private OutputBoostEnergyGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void outputBoostEnergyCostScalesEUt(GameTestHelper helper) {
        if (GTNAMachines2.DURATION_TESTER == null || GTNAMachines2.OUTPUT_BOOST_HATCHES[GTValues.LV] == null) {
            helper.fail("duration_tester and output_boost_hatch_lv must be enabled");
            return;
        }
        BlockPos controllerPos = new BlockPos(2, 2, 2);
        GTNAMachineGameTests.clearArea(helper, controllerPos);
        GTNAMachineGameTests.buildDurationTester(helper, controllerPos);
        BlockPos boostPos = controllerPos.offset(1, 1, 0);
        helper.setBlock(boostPos, GTNAMachines2.OUTPUT_BOOST_HATCHES[GTValues.LV].getBlock());

        MetaMachine placed = GTNAMachineGameTests.metaMachineAt(helper, controllerPos);
        if (!(placed instanceof WorkableElectricMultipleRecipesMachine controller)) {
            helper.fail("duration_tester is not a WorkableElectricMultipleRecipesMachine: " + placed);
            return;
        }
        MultiblockState state = controller.getMultiblockState();
        if (!controller.getPattern().checkPatternAt(state, false)) {
            helper.fail("duration_tester did not form with the output boost hatch");
            return;
        }
        controller.onStructureFormed();
        if (!(GTNAMachineGameTests.metaMachineAt(helper, boostPos) instanceof OutputBoostHatchPartMachine boost)) {
            helper.fail("no output boost hatch in the structure");
            return;
        }
        int multiplier = boost.getOutputMultiplier();

        GTRecipe consumer = GTRecipeTypes.ASSEMBLER_RECIPES.recipeBuilder(GTNACORE.id("gametest_boost_energy"))
                .inputItems(new ItemStack(Items.NETHER_STAR))
                .outputItems(new ItemStack(Items.STONE))
                .EUt(8).duration(20).buildRawRecipe();
        GTRecipe generator = GTRecipeTypes.ASSEMBLER_RECIPES.recipeBuilder(GTNACORE.id("gametest_boost_generator"))
                .inputItems(new ItemStack(Items.NETHER_STAR))
                .outputItems(new ItemStack(Items.STONE))
                .EUt(-8).duration(20).buildRawRecipe();

        var balance = GTNABalance.getHatches().outputBoostHatch;
        boolean previous = balance.energyScalesWithMultiplier;
        try {
            balance.energyScalesWithMultiplier = false;
            helper.assertTrue(GTNASpecialPartUtil.applyOutputBoostEnergyCost(controller, consumer) == consumer,
                    "with the config off the recipe must be unchanged");

            balance.energyScalesWithMultiplier = true;
            GTRecipe costed = GTNASpecialPartUtil.applyOutputBoostEnergyCost(controller, consumer);
            long eut = costed.getInputEUt().getTotalEU();
            helper.assertTrue(eut == 8L * multiplier,
                    "boosted EU/t must be 8 x " + multiplier + ", got " + eut);
            GTRecipe gen = GTNASpecialPartUtil.applyOutputBoostEnergyCost(controller, generator);
            helper.assertTrue(gen == generator, "a generator recipe (EU output) must not be changed");

            GTRecipe threaded = controller.getRecipeLogic().prepareForThread(consumer);
            helper.assertTrue(threaded != null, "the boosted recipe must still run on the thread path");
            long threadedEut = threaded.getInputEUt().getTotalEU();
            long parallels = Math.max(1, threaded.parallels);
            helper.assertTrue(threadedEut >= 8L * multiplier * parallels,
                    "the thread path must charge the boost energy: " + threadedEut + " EU/t for " + parallels +
                            " parallels");
        } finally {
            balance.energyScalesWithMultiplier = previous;
        }
        helper.succeed();
    }
}

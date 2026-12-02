package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.data.GTNAMachines;

/**
 * The three Dimensionally Transcendent machines share one aisle layout; each must keep its own controller in its
 * preview shape (a shared pattern factory let the last one registered take over the others' symbols).
 */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class DimensionallyTranscendentPatternGameTests {

    private DimensionallyTranscendentPatternGameTests() {}

    @GameTest(template = "empty_12", timeoutTicks = 40)
    public static void dimensionallyTranscendentPreviewsHaveTheirOwnController(GameTestHelper helper) {
        for (MultiblockMachineDefinition def : new MultiblockMachineDefinition[] {
                GTNAMachines.DIMENSIONALLY_TRANSCENDENT_DIRT_FORGE,
                GTNAMachines.DIMENSIONALLY_TRANSCENDENT_STEAM_BOILER,
                GTNAMachines.DIMENSIONALLY_TRANSCENDENT_STEAM_OVEN }) {
            var shapes = def.getMatchingShapes();
            helper.assertTrue(!shapes.isEmpty(), def.getId() + " has no preview shape");
            boolean found = false;
            for (var plane : shapes.get(0).getBlocks())
                for (var row : plane)
                    for (var info : row)
                        if (info != null && info.getBlockState().is(def.getBlock())) found = true;
            helper.assertTrue(found, def.getId() + ": its own controller is missing from its preview shape");
        }
        helper.succeed();
    }
}

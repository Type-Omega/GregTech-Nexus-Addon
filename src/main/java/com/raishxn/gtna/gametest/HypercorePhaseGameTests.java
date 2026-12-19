package com.raishxn.gtna.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.block.MEStorageCoreBlock;
import com.raishxn.gtna.common.data.GTNABlocks;
import com.raishxn.gtna.common.data.GTNAMachines;
import com.raishxn.gtna.common.machine.multiblock.energy.NexusMEHyperCoreMachine;
import com.raishxn.gtna.utils.Registries;

@GameTestHolder(GTNACORE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HypercorePhaseGameTests {

    private HypercorePhaseGameTests() {}

    @GameTest(template = "empty_16", timeoutTicks = 400, batch = "gtna_phasegate")
    public static void phaseGateRequiresAll320CraftingModules(GameTestHelper h) {
        var m = (NexusMEHyperCoreMachine) AutoBuildFormationGameTests.autoBuild(h, GTNAMachines.NEXUS_ME_HYPERCORE, 1,
                40);
        h.assertTrue(m.isFormed(), "unmodified production pattern forms");
        var level = h.getLevel();
        var unit = Registries.getBlock("ae2:crafting_unit");
        var slots = m.getMultiblockState().getCache().stream()
                .filter(pos -> {
                    var block = level.getBlockState(pos).getBlock();
                    return block == unit || block instanceof MEStorageCoreBlock core && core.isCraftingCore();
                }).map(BlockPos::immutable).toList();
        h.assertTrue(slots.size() == 320, "expected 320 module blocks, got " + slots.size());
        for (int i = 0; i < 319; i++)
            level.setBlock(slots.get(i), (i % 2 == 0 ? GTNABlocks.T4_CRAFTING_STORAGE_CORE :
                    GTNABlocks.T5_CRAFTING_STORAGE_CORE).get().defaultBlockState(), 2);
        level.setBlock(slots.get(319), GTNABlocks.T3_CRAFTING_STORAGE_CORE.get().defaultBlockState(), 2);
        h.assertTrue(m.checkPatternWithLock(), "mixed tiers form");
        m.onStructureFormed();
        h.assertTrue(m.modulesByTier()[3] == 319 && !m.isTranscendentMode() && m.phaseStartTick() < 0,
                "319 high-tier modules must not project a wave");
        level.setBlock(slots.get(319), GTNABlocks.T5_CRAFTING_STORAGE_CORE.get().defaultBlockState(), 2);
        h.assertTrue(m.checkPatternWithLock(), "a mixture entirely of T4/T5 forms");
        m.onStructureFormed();
        long start = m.phaseStartTick();
        h.assertTrue(m.modulesByTier()[3] == 320 && m.isTranscendentMode() && start == level.getGameTime(),
                "the completed matrix turns on the phase clock on the server");
        h.runAfterDelay(2, () -> {
            h.assertTrue(level.getGameTime() > start, "server clock advanced");
            m.onStructureFormed();
            h.assertTrue(start == m.phaseStartTick(), "an unchanged recheck cannot rewind the clock");
            level.removeBlock(slots.get(0), false);
            h.assertFalse(m.checkPatternWithLock(), "a missing module invalidates the physical pattern");
            m.onStructureInvalid();
            h.assertTrue(!m.isFormed() && !m.isTranscendentMode() && m.phaseStartTick() < 0,
                    "an invalid structure has no projected infinity");
            h.succeed();
        });
    }
}

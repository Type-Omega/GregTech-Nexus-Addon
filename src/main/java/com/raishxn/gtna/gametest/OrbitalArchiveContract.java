package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import com.raishxn.gtna.common.data.GTNABlocks;
import com.raishxn.gtna.common.data.multiblock.OrbitalBays;
import com.raishxn.gtna.common.machine.multiblock.energy.MEStorageMachine;
import com.raishxn.gtna.common.machine.multiblock.part.ae.GTNAMEStorageAccessPartMachine;

final class OrbitalArchiveContract {

    private OrbitalArchiveContract() {}

    static void verify(GameTestHelper helper, MEStorageMachine m) {
        var level = helper.getLevel();
        helper.assertTrue(m.isFormed() && m.isOrbital(), "default auto-build must form the empty orbital frame");
        var access = OrbitalBays.world(m, 2, 2, 47);
        var part = (GTNAMEStorageAccessPartMachine) MetaMachine.getMachine(level, access);
        helper.assertTrue(part != null && part.getCapacityBytes() == 0,
                "dock access exists; empty bays give zero bytes");
        var anchor = OrbitalBays.anchor(63);
        var a = OrbitalBays.world(m, anchor.getX(), anchor.getY(), anchor.getZ());
        var b = OrbitalBays.world(m, anchor.getX() + 1, anchor.getY() + 1, anchor.getZ() + 1);
        level.setBlock(a, GTNABlocks.T1_ME_STORAGE_CORE.get().defaultBlockState(), 2);
        level.setBlock(b, GTNABlocks.T3_ME_STORAGE_CORE.get().defaultBlockState(), 2);
        level.setBlock(OrbitalBays.world(m, 0, 28, 0), GTNABlocks.T5_ME_STORAGE_CORE.get().defaultBlockState(), 2);
        helper.assertTrue(m.checkPatternWithLock(), "two mixed storage tiers may occupy one bay");
        m.onStructureFormed();
        helper.assertTrue(m.bayCores(63) == 2 && m.renderCores() == 2, "only the two real slots counted");
        helper.assertTrue(part.getCapacityBytes() == GTNABlocks.T1_ME_STORAGE_CORE.get().getCapacity() +
                GTNABlocks.T3_ME_STORAGE_CORE.get().getCapacity(), "only real storage-core capacities add up");
        level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        helper.assertFalse(m.checkPatternWithLock(), "unrelated blocks in a bay do not match");
        level.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        level.removeBlock(access, false);
        helper.assertFalse(m.checkPatternWithLock(), "the orbital dock must have its access hatch");
        helper.succeed();
    }
}

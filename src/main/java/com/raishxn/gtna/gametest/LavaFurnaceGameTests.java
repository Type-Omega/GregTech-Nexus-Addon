package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.machine.multiblock.part.EnergyHatchPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.ItemBusPartMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNALavaFurnace;

@GameTestHolder(GTNACORE.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public final class LavaFurnaceGameTests {

    private LavaFurnaceGameTests() {}

    private static void buildShell(GameTestHelper h) {
        BlockState firebox = GTBlocks.FIREBOX_BRONZE.getDefaultState();
        BlockState casing = GTBlocks.CASING_BRONZE_BRICKS.getDefaultState();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                h.setBlock(new BlockPos(x, 1, z), firebox);
                h.setBlock(new BlockPos(x, 2, z), casing);
                h.setBlock(new BlockPos(x, 3, z), casing);
            }
        }
        h.setBlock(new BlockPos(1, 2, 1), Blocks.AIR.defaultBlockState());
        h.setBlock(new BlockPos(1, 3, 1), GTMachines.MUFFLER_HATCH[GTValues.LV].defaultBlockState());
        MetaMachine muffler = MetaMachine.getMachine(h.getLevel(), h.absolutePos(new BlockPos(1, 3, 1)));
        if (muffler != null) muffler.setFrontFacing(Direction.UP);
        h.setBlock(new BlockPos(0, 2, 0), GTMachines.ITEM_IMPORT_BUS[GTValues.LV].defaultBlockState());
        h.setBlock(new BlockPos(2, 2, 0), GTMachines.FLUID_EXPORT_HATCH[GTValues.LV].defaultBlockState());
        h.setBlock(new BlockPos(1, 2, 2), GTMachines.ENERGY_INPUT_HATCH[GTValues.MV].defaultBlockState());
        h.setBlock(new BlockPos(1, 2, 0), GTNALavaFurnace.LAVA_FURNACE.defaultBlockState());
    }

    @GameTest(template = "empty_12", batch = "lava_furnace", timeoutTicks = 260)
    public static void lava_furnace_forms_and_melts_cobblestone(GameTestHelper h) {
        buildShell(h);
        h.runAfterDelay(25, () -> {
            MetaMachine mm = MetaMachine.getMachine(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 0)));
            h.assertTrue(mm instanceof WorkableElectricMultiblockMachine, "expected Lava Furnace controller");
            WorkableElectricMultiblockMachine ctrl = (WorkableElectricMultiblockMachine) mm;
            if (!ctrl.isFormed()) {
                h.assertTrue(ctrl.checkPatternWithLock(), "Lava Furnace should form");
                ctrl.onStructureFormed();
            }

            if (MetaMachine.getMachine(h.getLevel(),
                    h.absolutePos(new BlockPos(0, 2, 0))) instanceof ItemBusPartMachine bus) {
                bus.getInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
            }
            if (MetaMachine.getMachine(h.getLevel(),
                    h.absolutePos(new BlockPos(1, 2, 2))) instanceof EnergyHatchPartMachine eh) {
                eh.energyContainer.addEnergy(32_000L);
            }
            ctrl.getRecipeLogic().updateTickSubscription();
        });
        h.runAfterDelay(35, () -> {
            MetaMachine mm = MetaMachine.getMachine(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 0)));
            WorkableElectricMultiblockMachine ctrl = (WorkableElectricMultiblockMachine) mm;
            h.assertTrue(ctrl != null && ctrl.getRecipeLogic().isWorking(),
                    "expected Lava Furnace to be working, status=" +
                            (ctrl != null ? ctrl.getRecipeLogic().getStatus() : "null"));
            h.succeed();
        });
    }

    @GameTest(template = "empty_12", batch = "lava_furnace", timeoutTicks = 40)
    public static void lava_furnace_rejects_missing_firebox(GameTestHelper h) {
        buildShell(h);
        h.setBlock(new BlockPos(0, 1, 0), Blocks.AIR.defaultBlockState());
        h.runAfterDelay(25, () -> {
            MetaMachine mm = MetaMachine.getMachine(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 0)));
            h.assertTrue(mm instanceof WorkableElectricMultiblockMachine, "expected Lava Furnace controller");
            h.assertFalse(((WorkableElectricMultiblockMachine) mm).checkPatternWithLock(),
                    "Lava Furnace must not form without full firebox base");
            h.succeed();
        });
    }
}

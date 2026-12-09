package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.data.GTNAMachines;

import java.lang.reflect.Field;

/**
 * A formed GTNA multi-recipe controller saved while working must not build its MultiblockState while its NBT loads:
 * at that point the block entity has no level yet, and a state built then keeps a null level forever.
 */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class GTNARecipeLogicLoadGameTests {

    private GTNARecipeLogicLoadGameTests() {}

    @GameTest(template = "empty_16", timeoutTicks = 20)
    public static void loadingAFormedControllerKeepsItsPatternStateForTheLevel(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, GTNAMachines.INTEGRATED_ORE_PROCESSOR.getBlock());
        BlockPos pos = helper.absolutePos(rel);
        var be = (MetaMachineBlockEntity) helper.getLevel().getBlockEntity(pos);
        var controller = (MultiblockControllerMachine) be.getMetaMachine();
        setField(controller, "isFormed", true);
        ((IRecipeLogicMachine) controller).getRecipeLogic().setStatus(RecipeLogic.Status.WORKING);
        CompoundTag tag = be.saveWithFullMetadata();

        BlockEntity loaded = BlockEntity.loadStatic(pos, helper.getLevel().getBlockState(pos), tag);
        helper.assertTrue(loaded instanceof MetaMachineBlockEntity, "the controller must reload from its NBT");
        var copy = (MultiblockControllerMachine) ((MetaMachineBlockEntity) loaded).getMetaMachine();
        helper.assertTrue(copy.isFormed(), "precondition: isFormed must come back from NBT");
        helper.assertTrue(getField(copy, "multiblockState") == null,
                "loading NBT before setLevel must not build the MultiblockState (it would keep a null level)");

        loaded.setLevel(helper.getLevel());
        copy.onLoad();
        helper.assertTrue(copy.getMultiblockState().getWorld() == helper.getLevel(),
                "after onLoad the pattern state must point at the controller's level");
        copy.onUnload();
        helper.succeed();
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field f = MultiblockControllerMachine.class.getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object getField(Object target, String name) {
        try {
            Field f = MultiblockControllerMachine.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}

package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.common.data.GTMachines;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import com.raishxn.gtna.common.data.GTNAUniversalPipes;
import com.raishxn.gtna.common.pipelike.universal.UniversalPipeBlockEntity;
import com.raishxn.gtna.common.pipelike.universal.UniversalPipeType;

/** Universal Pipe: pull mode from a blocked face, the per-second rate, no pull without it, and fluids. */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class UniversalPipeGameTests {

    private UniversalPipeGameTests() {}

    /** source at x=1, pipes at x=2..4, target at x=5; the first pipe's west face is the source. */
    private static void line(GameTestHelper helper, BlockPos sourceBlockPos, boolean pull) {
        var block = GTNAUniversalPipes.UNIVERSAL_PIPES[UniversalPipeType.MANGANESE.ordinal()].get();
        for (int x = 2; x <= 4; x++) helper.setBlock(new BlockPos(x, 2, 1), block);
        for (int x = 2; x <= 4; x++) {
            var pipe = pipe(helper, new BlockPos(x, 2, 1));
            pipe.setConnection(Direction.WEST, true, false);
            pipe.setConnection(Direction.EAST, true, false);
        }
        if (pull) pipe(helper, new BlockPos(2, 2, 1)).setBlocked(Direction.WEST, true);
    }

    private static UniversalPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
        return (UniversalPipeBlockEntity) helper.getBlockEntity(pos);
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos) {
        BlockEntity be = helper.getBlockEntity(pos);
        return be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve().orElseThrow();
    }

    private static int count(IItemHandler handler) {
        int n = 0;
        for (int i = 0; i < handler.getSlots(); i++) n += handler.getStackInSlot(i).getCount();
        return n;
    }

    private static void chests(GameTestHelper helper, int stacks) {
        helper.setBlock(new BlockPos(1, 2, 1), net.minecraft.world.level.block.Blocks.CHEST);
        helper.setBlock(new BlockPos(5, 2, 1), net.minecraft.world.level.block.Blocks.CHEST);
        var source = items(helper, new BlockPos(1, 2, 1));
        for (int i = 0; i < stacks; i++) source.insertItem(i, new ItemStack(Items.COBBLESTONE, 64), false);
    }

    @GameTest(template = "empty_12", timeoutTicks = 100)
    public static void universalPipePullsFromBlockedFace(GameTestHelper helper) {
        chests(helper, 1);
        line(helper, new BlockPos(1, 2, 1), true);
        helper.succeedWhen(() -> helper.assertTrue(count(items(helper, new BlockPos(5, 2, 1))) == 64,
                "the pipe must move the 64 items from the source chest to the target chest"));
    }

    /** Manganese moves 64 items per second: with 4 stacks waiting, the first second delivers at most 64. */
    @GameTest(template = "empty_12", timeoutTicks = 100)
    public static void universalPipeRespectsRate(GameTestHelper helper) {
        chests(helper, 4);
        line(helper, new BlockPos(1, 2, 1), true);
        helper.runAfterDelay(15, () -> {
            int moved = count(items(helper, new BlockPos(5, 2, 1)));
            helper.assertTrue(moved > 0 && moved <= 64, "first second must move 1..64 items, moved " + moved);
            helper.succeed();
        });
    }

    @GameTest(template = "empty_12", timeoutTicks = 60)
    public static void universalPipeDoesNotPullWithoutBlockedFace(GameTestHelper helper) {
        chests(helper, 1);
        line(helper, new BlockPos(1, 2, 1), false);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(count(items(helper, new BlockPos(5, 2, 1))) == 0,
                    "a pipe without a blocked face must not pull");
            helper.succeed();
        });
    }

    @GameTest(template = "empty_12", timeoutTicks = 100)
    public static void universalPipeMovesFluids(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 2, 1), GTMachines.STEEL_DRUM.getBlock());
        helper.setBlock(new BlockPos(5, 2, 1), GTMachines.STEEL_DRUM.getBlock());
        IFluidHandler source = helper.getBlockEntity(new BlockPos(1, 2, 1))
                .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).resolve().orElseThrow();
        source.fill(new FluidStack(Fluids.WATER, 8000), IFluidHandler.FluidAction.EXECUTE);
        line(helper, new BlockPos(1, 2, 1), true);
        helper.succeedWhen(() -> {
            IFluidHandler target = helper.getBlockEntity(new BlockPos(5, 2, 1))
                    .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).resolve().orElseThrow();
            helper.assertTrue(target.getFluidInTank(0).getAmount() == 8000,
                    "the pipe must move the 8000 mB of water to the target drum");
        });
    }

    /**
     * A line of pipes under three steam furnaces, placed after the pipes as a player does; steam pushed into the first
     * pipe (like a boiler's auto-output) must reach all three, not only the first.
     */
    @GameTest(template = "empty_12", timeoutTicks = 200)
    public static void universalPipeFeedsEveryMachineOnTheLine(GameTestHelper helper) {
        var block = GTNAUniversalPipes.UNIVERSAL_PIPES[UniversalPipeType.MANGANESE.ordinal()].get();
        for (int x = 2; x <= 4; x++) helper.setBlock(new BlockPos(x, 1, 1), block);
        for (int x = 2; x <= 4; x++) {
            var pipe = pipe(helper, new BlockPos(x, 1, 1));
            pipe.setConnection(Direction.WEST, true, false);
            pipe.setConnection(Direction.EAST, true, false);
        }
        for (int x = 2; x <= 4; x++) helper.setBlock(new BlockPos(x, 2, 1), GTMachines.STEAM_FURNACE.left().getBlock());
        int[] accepted = { 0 };
        helper.onEachTick(() -> accepted[0] += helper.getBlockEntity(new BlockPos(2, 1, 1))
                .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).resolve().orElseThrow()
                .fill(com.gregtechceu.gtceu.common.data.GTMaterials.Steam.getFluid(50),
                        IFluidHandler.FluidAction.EXECUTE));
        helper.succeedWhen(() -> {
            for (int x = 2; x <= 4; x++) {
                helper.assertTrue(pipe(helper, new BlockPos(x, 1, 1)).isConnected(Direction.UP),
                        "pipe at x=" + x + " did not connect up to the machine placed on it");
                IFluidHandler drum = helper.getBlockEntity(new BlockPos(x, 2, 1))
                        .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).resolve().orElseThrow();
                var entryPipe = pipe(helper, new BlockPos(2, 1, 1));
                var net = entryPipe.getUniversalNet();
                int routes = net == null ? -1 : net.getNetData(entryPipe.getPipePos(), Direction.WEST).size();
                helper.assertTrue(drum.getFluidInTank(0).getAmount() > 0,
                        "machine at x=" + x + " got no fluid; routes " +
                                routes + ", drum cap " + drum.getTanks() + ", pipe accepted " + accepted[0]);
            }
        });
    }
}

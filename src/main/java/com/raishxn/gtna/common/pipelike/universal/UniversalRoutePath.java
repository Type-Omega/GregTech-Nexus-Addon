package com.raishxn.gtna.common.pipelike.universal;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import org.jetbrains.annotations.Nullable;

/** One end of a Universal Pipe net: the pipe next to a block with items or fluids, and the face toward it. */
public record UniversalRoutePath(UniversalPipeBlockEntity targetPipe, Direction targetFacing, int distance) {

    private @Nullable BlockEntity neighbour(Level level) {
        return level.getBlockEntity(targetPipe.getPipePos().relative(targetFacing));
    }

    public @Nullable IItemHandler items(Level level) {
        var be = neighbour(level);
        return be == null ? null :
                be.getCapability(ForgeCapabilities.ITEM_HANDLER, targetFacing.getOpposite()).resolve().orElse(null);
    }

    public @Nullable IFluidHandler fluids(Level level) {
        var be = neighbour(level);
        return be == null ? null :
                be.getCapability(ForgeCapabilities.FLUID_HANDLER, targetFacing.getOpposite()).resolve().orElse(null);
    }
}

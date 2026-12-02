package com.raishxn.gtna.common.pipelike.universal;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.block.PipeBlock;
import com.gregtechceu.gtceu.api.blockentity.PipeBlockEntity;
import com.gregtechceu.gtceu.api.pipenet.IPipeNode;
import com.gregtechceu.gtceu.api.registry.registrate.provider.GTBlockstateProvider;
import com.gregtechceu.gtceu.client.model.pipe.PipeModel;

import net.minecraft.ChatFormatting;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import com.raishxn.gtna.common.data.GTNAUniversalPipes;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Universal Pipe (GTOCore port): one pipe for items and fluids, rated per tier. */
public class UniversalPipeBlock extends PipeBlock<UniversalPipeType, UniversalPipeProperties, LevelUniversalPipeNet> {

    public UniversalPipeBlock(Properties properties, UniversalPipeType type) {
        super(properties, type);
    }

    /** Any block entity offering items or fluids on that side, other than another Universal Pipe. */
    public static boolean hasStorage(@Nullable BlockEntity be, @Nullable Direction side) {
        if (be == null || be instanceof UniversalPipeBlockEntity) return false;
        return be.getCapability(ForgeCapabilities.ITEM_HANDLER, side).isPresent() ||
                be.getCapability(ForgeCapabilities.FLUID_HANDLER, side).isPresent();
    }

    @OnlyIn(Dist.CLIENT)
    public static BlockColor tintedColor() {
        return (state, level, pos, index) -> {
            if (level != null && pos != null && index == 0 &&
                    level.getBlockEntity(pos) instanceof PipeBlockEntity<?, ?> pipe && pipe.isPainted()) {
                return pipe.getPaintingColor();
            }
            return index == 0 || index == 1 ?
                    ((UniversalPipeBlock) state.getBlock()).pipeType.material.getMaterialRGB() : -1;
        };
    }

    @Override
    public void neighborChanged(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        Direction face = Direction.fromDelta(fromPos.getX() - pos.getX(), fromPos.getY() - pos.getY(),
                fromPos.getZ() - pos.getZ());
        if (face != null && level.getBlockEntity(pos) instanceof UniversalPipeBlockEntity pipe) pipe.autoConnect(face);
    }

    @Override
    public LevelUniversalPipeNet getWorldPipeNet(ServerLevel level) {
        return LevelUniversalPipeNet.getOrCreate(level);
    }

    @Override
    public BlockEntityType<? extends PipeBlockEntity<UniversalPipeType, UniversalPipeProperties>> getBlockEntityType() {
        return GTNAUniversalPipes.UNIVERSAL_PIPE_BE.get();
    }

    @Override
    public UniversalPipeProperties createRawData(BlockState state, @Nullable ItemStack stack) {
        return pipeType.properties;
    }

    @Override
    public UniversalPipeProperties createProperties(IPipeNode<UniversalPipeType, UniversalPipeProperties> pipeTile) {
        return pipeType.properties;
    }

    @Override
    public UniversalPipeProperties getFallbackType() {
        return pipeType.properties;
    }

    @Override
    public PipeModel createPipeModel(GTBlockstateProvider provider) {
        return new PipeModel(this, provider, pipeType.getThickness(), GTCEu.id("block/pipe/pipe_side"),
                GTCEu.id("block/pipe/pipe_large_in"));
    }

    @Override
    public boolean canPipesConnect(IPipeNode<UniversalPipeType, UniversalPipeProperties> selfTile, Direction side,
                                   IPipeNode<UniversalPipeType, UniversalPipeProperties> sideTile) {
        return selfTile instanceof UniversalPipeBlockEntity && sideTile instanceof UniversalPipeBlockEntity;
    }

    @Override
    public boolean canPipeConnectToBlock(IPipeNode<UniversalPipeType, UniversalPipeProperties> selfTile,
                                         Direction side, @Nullable BlockEntity tile) {
        return hasStorage(tile, side.getOpposite());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("gtna.universal_pipe.item_rate", pipeType.properties.itemsPerSecond()));
        tooltip.add(Component.translatable("gtna.universal_pipe.fluid_rate",
                pipeType.properties.fluidPerSecond() / 1000));
        tooltip.add(Component.translatable("gtna.universal_pipe.pull_mode").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("gtna.universal_pipe.origin")
                .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
    }
}

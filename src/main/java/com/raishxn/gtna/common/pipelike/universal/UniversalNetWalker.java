package com.raishxn.gtna.common.pipelike.universal;

import com.gregtechceu.gtceu.api.pipenet.PipeNetWalker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.raishxn.gtna.GTNACORE;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class UniversalNetWalker extends
                                PipeNetWalker<UniversalPipeBlockEntity, UniversalPipeProperties, UniversalPipeNet> {

    public static @Nullable List<UniversalRoutePath> createNetData(UniversalPipeNet net, BlockPos sourcePipe,
                                                                   Direction sourceFacing) {
        if (!(net.getLevel().getBlockEntity(sourcePipe) instanceof UniversalPipeBlockEntity)) return null;
        try {
            var walker = new UniversalNetWalker(net, sourcePipe, 1, new ArrayList<>());
            walker.sourcePipe = sourcePipe;
            walker.sourceFacing = sourceFacing;
            walker.traversePipeNet();
            return walker.routes;
        } catch (Exception e) {
            GTNACORE.LOGGER.error("error while creating net data for a Universal Pipe net", e);
        }
        return null;
    }

    private final List<UniversalRoutePath> routes;
    private BlockPos sourcePipe;
    private Direction sourceFacing;

    protected UniversalNetWalker(UniversalPipeNet net, BlockPos pos, int walked, List<UniversalRoutePath> routes) {
        super(net, pos, walked);
        this.routes = routes;
    }

    @NotNull
    @Override
    protected PipeNetWalker<UniversalPipeBlockEntity, UniversalPipeProperties, UniversalPipeNet> createSubWalker(
                                                                                                                 UniversalPipeNet net,
                                                                                                                 Direction facingToNextPos,
                                                                                                                 BlockPos nextPos,
                                                                                                                 int walkedBlocks) {
        var walker = new UniversalNetWalker(net, nextPos, walkedBlocks, routes);
        walker.sourcePipe = sourcePipe;
        walker.sourceFacing = sourceFacing;
        return walker;
    }

    @Override
    protected Class<UniversalPipeBlockEntity> getBasePipeClass() {
        return UniversalPipeBlockEntity.class;
    }

    @Override
    protected void checkPipe(UniversalPipeBlockEntity pipeTile, BlockPos pos) {}

    @Override
    protected void checkNeighbour(UniversalPipeBlockEntity pipeTile, BlockPos pipePos, Direction faceToNeighbour,
                                  @Nullable BlockEntity neighbourTile) {
        if (pipePos.equals(sourcePipe) && faceToNeighbour == sourceFacing) return;
        if (neighbourTile == null || neighbourTile instanceof UniversalPipeBlockEntity) return;
        if (UniversalPipeBlock.hasStorage(neighbourTile, faceToNeighbour.getOpposite())) {
            routes.add(new UniversalRoutePath(pipeTile, faceToNeighbour, getWalkedBlocks()));
        }
    }
}

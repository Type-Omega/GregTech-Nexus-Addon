package com.raishxn.gtna.common.pipelike.universal;

import com.gregtechceu.gtceu.api.pipenet.LevelPipeNet;
import com.gregtechceu.gtceu.api.pipenet.Node;
import com.gregtechceu.gtceu.api.pipenet.PipeNet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Caches, per pipe and entry face, the ends of the net sorted by distance. */
public class UniversalPipeNet extends PipeNet<UniversalPipeProperties> {

    private final Long2ObjectOpenHashMap<List<UniversalRoutePath>> netData = new Long2ObjectOpenHashMap<>();

    public UniversalPipeNet(LevelPipeNet<UniversalPipeProperties, ? extends PipeNet<UniversalPipeProperties>> world) {
        super(world);
    }

    public List<UniversalRoutePath> getNetData(BlockPos pipePos, Direction facing) {
        long key = pipePos.asLong() * 8 + facing.ordinal();
        var data = netData.get(key);
        if (data == null) {
            data = UniversalNetWalker.createNetData(this, pipePos, facing);
            if (data == null) return List.of();
            data.sort(Comparator.comparingInt(UniversalRoutePath::distance));
            netData.put(key, data);
        }
        return data;
    }

    @Override
    public void onNeighbourUpdate(BlockPos fromPos) {
        netData.clear();
    }

    @Override
    public void onPipeConnectionsUpdate() {
        netData.clear();
    }

    @Override
    protected void transferNodeData(Map<BlockPos, Node<UniversalPipeProperties>> transferredNodes,
                                    PipeNet<UniversalPipeProperties> parentNet) {
        super.transferNodeData(transferredNodes, parentNet);
        netData.clear();
        ((UniversalPipeNet) parentNet).netData.clear();
    }

    @Override
    protected void writeNodeData(UniversalPipeProperties nodeData, CompoundTag tag) {
        tag.putLong("Items", nodeData.itemsPerSecond());
        tag.putLong("Fluid", nodeData.fluidPerSecond());
    }

    @Override
    protected UniversalPipeProperties readNodeData(CompoundTag tag) {
        return new UniversalPipeProperties(tag.getLong("Items"), tag.getLong("Fluid"));
    }
}

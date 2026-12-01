package com.raishxn.gtna.common.pipelike.universal;

import com.gregtechceu.gtceu.api.pipenet.LevelPipeNet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

public class LevelUniversalPipeNet extends LevelPipeNet<UniversalPipeProperties, UniversalPipeNet> {

    public static LevelUniversalPipeNet getOrCreate(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(tag -> new LevelUniversalPipeNet(level, tag),
                () -> new LevelUniversalPipeNet(level), "gtna_universal_pipe_net");
    }

    public LevelUniversalPipeNet(ServerLevel level) {
        super(level);
    }

    public LevelUniversalPipeNet(ServerLevel level, CompoundTag tag) {
        super(level, tag);
    }

    @Override
    protected UniversalPipeNet createNetInstance() {
        return new UniversalPipeNet(this);
    }
}

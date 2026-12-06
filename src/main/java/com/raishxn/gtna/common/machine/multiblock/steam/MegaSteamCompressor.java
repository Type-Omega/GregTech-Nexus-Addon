package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

/** GTNL's mega compressor: a fixed 256 parallel (no buttons), EV recipes and the steam overclock. */
public class MegaSteamCompressor extends AdjustableSteamParallelMachine {

    public MegaSteamCompressor(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.COMPRESSOR_RECIPES, LargeSteamSpecs.MEGA_COMPRESSOR, false, args);
    }
}

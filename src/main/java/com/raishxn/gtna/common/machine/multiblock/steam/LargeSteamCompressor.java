package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class LargeSteamCompressor extends AdjustableSteamParallelMachine {

    public LargeSteamCompressor(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.COMPRESSOR_RECIPES, LargeSteamSpecs.COMPRESSOR, true, args);
    }
}

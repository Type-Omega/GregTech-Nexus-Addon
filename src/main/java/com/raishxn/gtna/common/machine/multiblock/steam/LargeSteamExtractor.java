package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class LargeSteamExtractor extends AdjustableSteamParallelMachine {

    public LargeSteamExtractor(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.EXTRACTOR_RECIPES, LargeSteamSpecs.EXTRACTOR, true, args);
    }
}

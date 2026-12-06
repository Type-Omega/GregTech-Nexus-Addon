package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class LargeSteamOreWasher extends AdjustableSteamParallelMachine {

    public LargeSteamOreWasher(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.ORE_WASHER_RECIPES, LargeSteamSpecs.ORE_WASHER, true, args);
    }
}

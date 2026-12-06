package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class LargeSteamAlloySmelter extends AdjustableSteamParallelMachine {

    public LargeSteamAlloySmelter(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.ALLOY_SMELTER_RECIPES, LargeSteamSpecs.ALLOY_SMELTER, true, args);
    }
}

package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class LargeSteamFurnace extends AdjustableSteamParallelMachine {

    public LargeSteamFurnace(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.FURNACE_RECIPES, LargeSteamSpecs.FURNACE, true, args);
    }
}

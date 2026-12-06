package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class LargeSteamHammer extends AdjustableSteamParallelMachine {

    public LargeSteamHammer(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.FORGE_HAMMER_RECIPES, LargeSteamSpecs.HAMMER, true, args);
    }
}

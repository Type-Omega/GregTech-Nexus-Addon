package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

import com.raishxn.gtna.common.data.GTNARecipeType;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class SteamWoodcutter extends AdjustableSteamParallelMachine {

    public SteamWoodcutter(IMachineBlockEntity holder, Object... args) {
        super(holder, GTNARecipeType.WOODCUTTER_RECIPES, LargeSteamSpecs.WOODCUTTER, true, args);
    }
}

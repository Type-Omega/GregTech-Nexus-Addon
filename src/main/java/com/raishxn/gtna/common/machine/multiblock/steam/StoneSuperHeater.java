package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

import com.raishxn.gtna.common.data.GTNARecipeType;

/**
 * Recipe logic and parallel buttons live in {@link AdjustableSteamParallelMachine}; numbers in {@link LargeSteamSpecs}.
 */
public class StoneSuperHeater extends AdjustableSteamParallelMachine {

    public StoneSuperHeater(IMachineBlockEntity holder, Object... args) {
        super(holder, GTNARecipeType.SUPERHEATER_RECIPES, LargeSteamSpecs.SUPERHEATER, true, args);
    }
}

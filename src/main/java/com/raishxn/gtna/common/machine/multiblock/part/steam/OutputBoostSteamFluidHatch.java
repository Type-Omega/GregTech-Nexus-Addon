package com.raishxn.gtna.common.machine.multiblock.part.steam;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;

import com.raishxn.gtna.api.machine.feature.GTNAOutputBoostFluidPart;
import com.raishxn.gtna.common.machine.multiblock.part.OutputBoostHatchPartMachine;

/** ULV fluid output hatch for steam multiblocks that multiplies fluid outputs, beside the steam output bus. */
public class OutputBoostSteamFluidHatch extends FluidHatchPartMachine implements GTNAOutputBoostFluidPart {

    public OutputBoostSteamFluidHatch(IMachineBlockEntity holder, Object... args) {
        super(holder, GTValues.ULV, IO.OUT, INITIAL_TANK_CAPACITY_1X, 1, args);
    }

    @Override
    public int gtna$getOutputMultiplier() {
        return OutputBoostHatchPartMachine.getMultiplierForTier(getTier());
    }
}

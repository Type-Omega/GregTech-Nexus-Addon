package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import com.raishxn.gtna.utils.GTNASpecialPartUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * EN: applies the Output Boost energy cost before the parts' modifiers and the overclock, for every multiblock.
 * PT: aplica o custo de energia do Output Boost antes dos modificadores das peças e do overclock, em todo multibloco.
 * ZH: 在所有多方块中，于部件修改器和超频之前应用增产仓的能量代价。
 */
@Mixin(value = WorkableMultiblockMachine.class, remap = false)
public abstract class OutputBoostEnergyMixin {

    @ModifyVariable(method = "doModifyRecipe", at = @At("HEAD"), argsOnly = true)
    private GTRecipe gtna$outputBoostEnergyCost(GTRecipe recipe) {
        return GTNASpecialPartUtil.applyOutputBoostEnergyCost((WorkableMultiblockMachine) (Object) this, recipe);
    }
}

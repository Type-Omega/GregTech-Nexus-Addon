package com.raishxn.gtna.common.machine.trait;

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;

import com.raishxn.gtna.api.machine.IZeroEnergyMachine;
import com.raishxn.gtna.utils.GTNARecipeUtils;

import java.util.List;

/** Keeps the summed EU/t of a machine's threads within what its energy input can deliver per tick. */
final class ThreadEnergyBudget {

    private ThreadEnergyBudget() {}

    /**
     * @return {@code true} when {@code candidate} can start next to the active threads without the machine
     *         drawing more EU/t than its energy input provides, or when the machine has no plain energy input
     */
    static boolean fits(IRecipeLogicMachine machine, List<GTNARecipeUtils.ActiveRecipe> active, GTRecipe candidate) {
        if (machine instanceof IZeroEnergyMachine) return true;
        if (!(machine instanceof WorkableElectricMultiblockMachine electric)) return true;
        var container = electric.getEnergyContainer();
        if (container == null) return true;
        long budget = saturatedMultiply(container.getInputVoltage(), container.getInputAmperage());
        // EN: no plain input (wireless or module energy) means another system pays; do not block threads here.
        // PT: sem entrada comum (energia sem fio ou de módulo), outro sistema paga; não bloquear threads aqui.
        // ZH: 没有普通能量输入（无线或模块供能）时由其他系统支付，此处不限制线程。
        if (budget <= 0) return true;
        long wanted = eut(candidate);
        if (wanted <= 0) return true;
        for (GTNARecipeUtils.ActiveRecipe recipe : active) {
            wanted += eut(recipe.recipe);
            if (wanted > budget) return false;
        }
        return wanted <= budget;
    }

    private static long eut(GTRecipe recipe) {
        if (recipe == null) return 0;
        return Math.max(0, RecipeHelper.getRealEUt(recipe).getTotalEU());
    }

    private static long saturatedMultiply(long a, long b) {
        if (a <= 0 || b <= 0) return 0;
        return a > Long.MAX_VALUE / b ? Long.MAX_VALUE : a * b;
    }
}

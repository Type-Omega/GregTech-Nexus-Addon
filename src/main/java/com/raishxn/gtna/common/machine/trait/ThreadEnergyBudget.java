package com.raishxn.gtna.common.machine.trait;

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;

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

    /** EU/t the machine's plain energy input delivers per tick, or 0 when it has none. */
    static long budget(IRecipeLogicMachine machine) {
        if (machine instanceof IZeroEnergyMachine) return 0;
        if (!(machine instanceof WorkableElectricMultiblockMachine electric)) return 0;
        var container = electric.getEnergyContainer();
        if (container == null) return 0;
        return saturatedMultiply(container.getInputVoltage(), container.getInputAmperage());
    }

    /**
     * Undoes overclock steps of {@code prepared} until its EU/t is at most {@code limit}, never going below the
     * un-overclocked EU/t of {@code original} (times its parallels). Each step divides EU/t by 4 and multiplies the
     * duration by the same per-step factor the overclock used.
     *
     * @return {@code prepared} itself when it already fits or was not overclocked, else a slower copy
     */
    static GTRecipe downclock(GTRecipe original, GTRecipe prepared, long limit) {
        long eut = eut(prepared);
        if (limit <= 0 || eut <= limit) return prepared;
        long base = eut(original) * Math.max(1, prepared.parallels);
        if (base <= 0 || eut <= base) return prepared;
        double steps = Math.log((double) eut / base) / Math.log(4);
        if (steps < 1) return prepared;
        double durationPerStep = Math.pow(Math.max(1.0, (double) original.duration / prepared.duration), 1 / steps);
        int undo = 0;
        long current = eut;
        while (current > limit && undo < (int) Math.round(steps)) {
            current /= 4;
            undo++;
        }
        if (undo == 0) return prepared;
        return ModifierFunction.builder()
                .eutMultiplier(Math.pow(0.25, undo))
                .durationMultiplier(Math.pow(durationPerStep, undo))
                .build()
                .apply(prepared);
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

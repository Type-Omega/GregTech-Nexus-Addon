package com.raishxn.gtna.common.machine.trait;

import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.api.machine.IZeroEnergyMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.WorkableElectricMultipleRecipesMachine;
import com.raishxn.gtna.common.machine.multiblock.steam.AdjustableSteamParallelMachine;
import com.raishxn.gtna.utils.GTNASpecialPartUtil;

/** Builds the recipe one thread runs (energy-free, Godforge, steam and electric paths). */
final class ThreadRecipePreparer {

    private final IRecipeLogicMachine machine;

    ThreadRecipePreparer(IRecipeLogicMachine machine) {
        this.machine = machine;
    }

    /**
     * Applies parallel, overclock and hatch modifiers to a recipe for one thread.
     *
     * @return the recipe to run, or {@code null} when it cannot run
     */
    GTRecipe prepare(GTRecipe recipe, int maxParallel, int remainingBudget) {
        GTRecipe recipeToRun;
        if (machine instanceof IZeroEnergyMachine zeroEnergy) {
            // No energy: strip EU, parallelise from the (stripped) inputs and force a fixed duration.
            GTRecipe base = recipe.copy();
            stripEnergyContents(base);
            int cap = maxParallel;
            // GTCEu's ParallelLogic.getMaxByInput returns 0 for these (vanilla-converted) furnace recipes
            // even though the machine sees the items, so compute the input budget directly instead.
            int byInput = cap > 1 ? computeZeroEnergyParallel(base, cap) : 1;
            int byOutput = byInput > 0 ?
                    ParallelLogic.limitByOutputMerging((IRecipeCapabilityHolder) machine, base, byInput,
                            ((IRecipeLogicMachine) machine)::canVoidRecipeOutputs, java.util.Collections.emptyList()) :
                    0;
            int feasibleParallel = byOutput > 0 ? byOutput : Math.max(1, byInput);
            int inLists = ((IRecipeCapabilityHolder) machine).getCapabilitiesForIO(IO.IN).size();
            long visibleItems = 0;
            for (var hl : ((IRecipeCapabilityHolder) machine).getCapabilitiesForIO(IO.IN)) {
                for (var h : hl.getCapability(ItemRecipeCapability.CAP)) {
                    for (Object c : h.getContents()) {
                        if (c instanceof net.minecraft.world.item.ItemStack stack) visibleItems += stack.getCount();
                    }
                }
            }
            GTNACORE.LOGGER.debug(
                    "[GTNA][ZeroEnergy] recipe={} cap={} byInput={} byOutput={} feasibleParallel={} inLists={} visibleItems={}",
                    recipe.getId(), cap, byInput, byOutput, feasibleParallel, inLists, visibleItems);
            recipeToRun = base;
            if (feasibleParallel > 1) {
                recipeToRun = ModifierFunction.builder()
                        .modifyAllContents(ContentModifier.multiplier(feasibleParallel))
                        .parallels(feasibleParallel)
                        .build()
                        .apply(recipeToRun);
            }
            int forcedDuration = zeroEnergy.gtna$recipeDuration();
            if (forcedDuration > 0) {
                recipeToRun.duration = forcedDuration;
            }
        } else
            if (machine instanceof com.raishxn.gtna.common.machine.multiblock.godforge.GodforgeModuleMachine module) {
                // Each thread is priced and paid by the module's own GTNH modifier (wireless EU in beforeWorking).
                var modifier = com.raishxn.gtna.common.machine.multiblock.godforge.GodforgeModuleMachine
                        .recipeModifier(module, recipe);
                if (modifier == ModifierFunction.NULL) return null;
                recipeToRun = modifier.apply(recipe);
                if (recipeToRun == null) return null;
            } else if (machine instanceof AdjustableSteamParallelMachine steamMachine) {
                recipeToRun = steamMachine.createThreadedRecipe(
                        GTNASpecialPartUtil.applyOutputBoostEnergyCost(steamMachine, recipe));
                if (recipeToRun == null) return null;
            } else {
                if (machine instanceof WorkableElectricMultipleRecipesMachine threaded) {
                    // EN: the machine's own modifier, so subclass checks (PCB tier cap, fusion start heat) apply.
                    // PT: o modificador da própria máquina, para valerem as checagens das subclasses (teto da PCB,
                    // calor inicial da fusão).
                    // ZH: 使用机器自己的修改器，使子类的检查（PCB 等级上限、聚变启动热量）生效。
                    var own = remainingBudget == Integer.MAX_VALUE ? threaded.getRecipeModifier() :
                            threaded.getRecipeModifier(remainingBudget);
                    // EN: this path skips doModifyRecipe, so the Output Boost energy cost is added here.
                    // PT: este caminho não passa pelo doModifyRecipe, então o custo de energia do boost entra aqui.
                    // ZH: 此路径不经过 doModifyRecipe，因此在此加入增产仓的能量代价。
                    GTRecipe costed = GTNASpecialPartUtil.applyOutputBoostEnergyCost(threaded, recipe);
                    var modifier = own.getModifier((MetaMachine) machine, costed);
                    recipeToRun = modifier == null ? null : modifier.apply(costed);
                } else {
                    // EN: a GTCEu (or other addon) multiblock: each thread runs the machine's full GTCEu modifier
                    // chain (parallel hatch, coil overclock ...), exactly like its single recipe would.
                    // PT: multibloco do GTCEu (ou de outro addon): cada thread passa pela cadeia completa de
                    // modificadores do GTCEu da máquina (parallel hatch, overclock da coil ...), como a receita única.
                    // ZH: GTCEu（或其他附属）的多方块：每个线程都经过机器完整的 GTCEu 修改器链（并行仓、线圈超频等），
                    // 与其单配方运行时完全一致。
                    recipeToRun = machine.fullModifyRecipe(recipe.copy());
                }
                if (recipeToRun == null) return null;
            }

        if (machine instanceof WorkableElectricMultipleRecipesMachine customMachine) {
            double durationMultiplier = customMachine.getDurationMultiplier(RecipeHelper.getRecipeEUtTier(recipe));

            if (durationMultiplier < 0.999) {
                var hatchModifier = ModifierFunction.builder()
                        .durationMultiplier(durationMultiplier)
                        .build();
                recipeToRun = hatchModifier.apply(recipeToRun);
            }

            // Output boost is intentionally NOT applied here: the RecipeHelper mixin already
            // multiplies outputs (match and execution) from the parts implementing
            // GTNAOutputBoostItemPart/FluidPart, and the dedicated OutputBoostHatchPartMachine
            // implements both. Applying it here too squared the boost (M -> M^2) and made the
            // simulated match demand M^2 free space. Single source of truth: GTNASpecialPartUtil.
        }

        return recipeToRun;
    }

    /**
     * Zero-energy parallel budget computed directly from what the machine can see, because GTCEu's
     * {@code ParallelLogic.getMaxByInput} returns 0 for vanilla-converted furnace recipes even when
     * the inputs are present.
     */
    int computeZeroEnergyParallel(GTRecipe recipe, int cap) {
        IRecipeCapabilityHolder holder = (IRecipeCapabilityHolder) machine;
        long parallel = cap;
        for (Content content : recipe.getInputContents(ItemRecipeCapability.CAP)) {
            Ingredient ing = ItemRecipeCapability.CAP.of(content.content);
            if (ing == null || ing.isEmpty()) continue;
            long perCraft = ing instanceof SizedIngredient sized ? Math.max(1, sized.getAmount()) : 1;
            long available = 0;
            for (var hl : holder.getCapabilitiesForIO(IO.IN)) {
                for (var h : hl.getCapability(ItemRecipeCapability.CAP)) {
                    for (Object c : h.getContents()) {
                        if (c instanceof ItemStack stack && !stack.isEmpty() && ing.test(stack)) {
                            available += stack.getCount();
                        }
                    }
                }
            }
            parallel = Math.min(parallel, available / perCraft);
        }
        for (Content content : recipe.getInputContents(FluidRecipeCapability.CAP)) {
            FluidIngredient ing = FluidRecipeCapability.CAP.of(content.content);
            if (ing == null || ing.isEmpty()) continue;
            long perCraft = Math.max(1, ing.getAmount());
            long available = 0;
            for (var hl : holder.getCapabilitiesForIO(IO.IN)) {
                for (var h : hl.getCapability(FluidRecipeCapability.CAP)) {
                    for (Object c : h.getContents()) {
                        if (c instanceof FluidStack stack && !stack.isEmpty() && ing.test(stack)) {
                            available += stack.getAmount();
                        }
                    }
                }
            }
            parallel = Math.min(parallel, available / perCraft);
        }
        return (int) Math.max(0, Math.min(parallel, cap));
    }

    /** Removes every EU content so a zero-energy machine can run an electric recipe for free. */
    static void stripEnergyContents(GTRecipe recipe) {
        recipe.inputs.remove(EURecipeCapability.CAP);
        recipe.tickInputs.remove(EURecipeCapability.CAP);
        recipe.outputs.remove(EURecipeCapability.CAP);
        recipe.tickOutputs.remove(EURecipeCapability.CAP);
    }
}

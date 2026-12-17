package com.raishxn.gtna.common.machine.trait;

import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

import com.raishxn.gtna.common.machine.multiblock.electric.UniversalFactoryMachine;
import com.raishxn.gtna.common.machine.multiblock.part.ae.GTNAMEPatternBufferPartMachine;
import com.raishxn.gtna.config.GTNABalance;

import java.util.ArrayList;
import java.util.List;

/** Finds candidate recipes for free threads: pattern-buffer cache first, then a fair search per recipe type. */
final class ThreadRecipeSearch {

    private final IRecipeLogicMachine machine;

    ThreadRecipeSearch(IRecipeLogicMachine machine) {
        this.machine = machine;
    }

    List<GTRecipe> collectPossibleRecipes(int searchLimit) {
        List<GTRecipe> possibleRecipes = new ArrayList<>(searchLimit);
        var recipeTypes = machine.getRecipeTypes();
        if (recipeTypes == null || recipeTypes.length == 0) {
            recipeTypes = new GTRecipeType[] { machine.getRecipeType() };
        }

        // === FAST-PATH: receitas cacheadas direto do pattern buffer ===
        collectCachedBufferRecipes(possibleRecipes, recipeTypes);
        int bufferHits = possibleRecipes.size();
        int fallbackSearches = 0;
        int fallbackFound = 0;

        // === FALLBACK: busca com distribuição justa entre tipos ===
        if (possibleRecipes.size() < searchLimit) {
            int remaining = searchLimit - possibleRecipes.size();
            int perTypeLimit = Math.max(4, remaining / Math.max(1, recipeTypes.length));

            for (var recipeType : recipeTypes) {
                if (recipeType == null) continue;
                if (!isConfiguredRecipeTypeAllowed(recipeType)) continue;
                fallbackSearches++;
                int found = 0;
                var recipeIterator = recipeType.searchRecipe(
                        (IRecipeCapabilityHolder) machine, recipe -> true);
                while (recipeIterator.hasNext() && found < perTypeLimit && possibleRecipes.size() < searchLimit) {
                    GTRecipe recipe = recipeIterator.next();
                    if (recipe == null || containsRecipe(possibleRecipes, recipe)) continue;
                    possibleRecipes.add(recipe);
                    found++;
                    fallbackFound++;
                }
            }
        }
        if (ThreadSearchTelemetry.isEnabled()) {
            ThreadSearchTelemetry.recordCall(bufferHits, fallbackSearches, fallbackFound, possibleRecipes.size());
        }
        return possibleRecipes;
    }

    /**
     * Fast-path: percorre os slots do pattern buffer que têm itens pendentes.
     * Se o slot já tem um cachedRecipeId, faz lookup direto por ID → O(1).
     * Isso evita o searchRecipe() cego que é O(n) por recipe type.
     */
    void collectCachedBufferRecipes(List<GTRecipe> target, GTRecipeType[] recipeTypes) {
        if (!(machine instanceof IMultiController multiController)) return;
        MetaMachine metaMachine = (MetaMachine) machine;
        if (metaMachine.getLevel() == null) return;
        RecipeManager recipeManager = metaMachine.getLevel().getRecipeManager();

        for (IMultiPart part : multiController.getParts()) {
            if (!(part instanceof GTNAMEPatternBufferPartMachine buffer)) continue;
            for (int i = 0; i < buffer.getMaxPatternCount(); i++) {
                var slot = buffer.getInternalInventory()[i];
                if (slot.isItemEmpty() && slot.isFluidEmpty()) continue;

                var config = buffer.getSlotConfigs()[i];
                String cachedId = config.getCachedRecipeId();
                if (cachedId.isBlank()) continue;

                ResourceLocation recipeRL = ResourceLocation.tryParse(cachedId);
                if (recipeRL == null) continue;

                // Lookup direto por ID via RecipeManager → O(1)
                var optional = recipeManager.byKey(recipeRL);
                if (optional.isPresent() && optional.get() instanceof GTRecipe gtRecipe) {
                    if (isAllowedRecipeType(gtRecipe, recipeTypes) && buffer.gtna$slotAcceptsRecipe(i, gtRecipe) &&
                            !containsRecipe(target, gtRecipe)) {
                        target.add(gtRecipe);
                    }
                }
            }
        }
    }

    boolean isAllowedRecipeType(GTRecipe recipe, GTRecipeType[] recipeTypes) {
        if (!isConfiguredRecipeTypeAllowed(recipe.getType())) return false;
        for (GTRecipeType recipeType : recipeTypes) {
            if (recipeType == recipe.getType()) return true;
        }
        return false;
    }

    boolean isConfiguredRecipeTypeAllowed(GTRecipeType recipeType) {
        if (recipeType == null) return false;
        if (!(machine instanceof UniversalFactoryMachine)) return true;
        var allowed = GTNABalance.getUniversalFactory().allowedRecipeTypes;
        return allowed.isEmpty() || allowed.contains(recipeType.registryName.toString());
    }

    static boolean containsRecipe(List<GTRecipe> possibleRecipes, GTRecipe candidate) {
        for (GTRecipe existing : possibleRecipes) {
            if (existing == candidate) {
                return true;
            }
            if (existing != null && candidate != null && existing.id != null && existing.id.equals(candidate.id)) {
                return true;
            }
        }
        return false;
    }
}

package com.raishxn.gtna.common.machine.trait;

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import com.raishxn.gtna.api.machine.feature.IPatternBufferModeHost;
import com.raishxn.gtna.api.machine.feature.IPatternBufferModeProvider;
import com.raishxn.gtna.api.machine.feature.PatternBufferModeSelection;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Mirrors the pattern-buffer mode of a started recipe onto the controller. */
final class PatternBufferModeMirror {

    private final IRecipeLogicMachine machine;

    PatternBufferModeMirror(IRecipeLogicMachine machine) {
        this.machine = machine;
    }

    void notifyPatternBufferProviders(GTRecipe recipe) {
        for (IPatternBufferModeProvider provider : getPatternBufferProviders()) {
            provider.gtna$onRecipeStarted(recipe);
        }
    }

    List<IPatternBufferModeProvider> getPatternBufferProviders() {
        List<IPatternBufferModeProvider> providers = new ArrayList<>();
        if (machine instanceof IMultiController multiController) {
            for (IMultiPart part : multiController.getParts()) {
                if (part instanceof IPatternBufferModeProvider provider) {
                    providers.add(provider);
                }
            }
        }
        return providers;
    }

    /**
     * Mode to mirror onto the controller when this recipe starts: the mode pinned on the
     * pattern-buffer slot that serves it, falling back to the recipe's own type for AUTO slots.
     *
     * @return the mode id to apply, or {@code null} when no buffer and no recipe type provide one
     */
    @Nullable
    String resolvePatternBufferModeId(GTRecipe recipe) {
        String preferredModeId = null;
        for (IPatternBufferModeProvider provider : getPatternBufferProviders()) {
            String candidate = provider.gtna$getPreferredModeForRecipe(recipe);
            if (candidate != null && !candidate.isBlank()) {
                preferredModeId = candidate;
                break;
            }
        }
        GTRecipeType recipeType = recipe.getType();
        String recipeTypeId = recipeType == null || recipeType.registryName == null ? null :
                recipeType.registryName.toString();
        return PatternBufferModeSelection.select(preferredModeId, recipeTypeId);
    }

    /** Applies the recipe's exact type id as the mirrored mode, when the recipe has one. */
    void applyRecipeTypeMode(IPatternBufferModeHost host, GTRecipe recipe) {
        GTRecipeType recipeType = recipe.getType();
        if (recipeType != null && recipeType.registryName != null) {
            host.gtna$applyPatternBufferMode(recipeType.registryName.toString(), recipe);
        }
    }
}

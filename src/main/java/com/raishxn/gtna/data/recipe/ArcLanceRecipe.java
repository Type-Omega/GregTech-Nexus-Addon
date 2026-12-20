package com.raishxn.gtna.data.recipe;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.data.recipes.FinishedRecipe;

import com.raishxn.gtna.common.data.GTNAItems;
import com.raishxn.gtna.common.data.GTNAMaterials;
import com.raishxn.gtna.common.item.ArcLanceItem;

import java.util.function.Consumer;

final class ArcLanceRecipe {

    private ArcLanceRecipe() {}

    static void register(Consumer<FinishedRecipe> provider) {
        GTRecipeTypes.ASSEMBLER_RECIPES.recipeBuilder("vajra_assembly")
                .inputItems(ChemicalHelper.get(TagPrefix.plateDouble, GTNAMaterials.Echoite), 2)
                .inputItems(GTNAItems.HYDRAULIC_STEAM_JET_SPEWER.get(), 1)
                .inputItems(GTNAItems.HYDRAULIC_MOTOR.get(), 1)
                .inputItems(GTItems.INTEGRATED_CIRCUIT_MV.get(), 2)
                .inputItems(GTItems.BATTERY_MV_LITHIUM.get(), 2)
                .inputItems(GTItems.EMITTER_MV.get(), 2)
                .inputFluids(GTMaterials.SolderingAlloy.getFluid(144))
                .outputItems(ArcLanceItem.registeredItem().getDefaultInstance())
                .duration(600)
                .EUt(120)
                .save(provider);
    }
}

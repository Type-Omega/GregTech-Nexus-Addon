package com.raishxn.gtna.data.recipe;

import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.gregtechceu.gtceu.data.recipe.VanillaRecipeHelper;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraftforge.common.Tags;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNALavaFurnace;
import com.raishxn.gtna.common.data.GTNARecipeType;

import java.util.function.Consumer;

/**
 * Controller and processing recipes for {@link GTNALavaFurnace#LAVA_FURNACE}.
 */
public final class GTNALavaFurnaceRecipes {

    private GTNALavaFurnaceRecipes() {}

    public static void register(Consumer<FinishedRecipe> provider) {
        VanillaRecipeHelper.addShapedRecipe(provider, true, GTNACORE.id("lava_furnace"),
                GTNALavaFurnace.LAVA_FURNACE.asStack(),
                "ABA",
                "CDC",
                "ABA",
                'A', new com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry(
                        TagPrefix.plateDouble, GTMaterials.Copper),
                'B', new com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry(
                        TagPrefix.plateDouble, GTMaterials.WroughtIron),
                'C', new com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry(
                        TagPrefix.cableGtHex, GTMaterials.Tin),
                'D', GTMultiMachines.STEAM_OVEN.asStack());

        GTNARecipeType.LAVA_FURNACE_RECIPES.recipeBuilder(GTNACORE.id("lava_furnace/cobblestone"))
                .inputItems(Tags.Items.COBBLESTONE, 1)
                .outputFluids(GTMaterials.Lava.getFluid(1000))
                .EUt(16)
                .duration(200)
                .save(provider);

        GTNARecipeType.LAVA_FURNACE_RECIPES.recipeBuilder(GTNACORE.id("lava_furnace/stone"))
                .inputItems(Tags.Items.STONE, 1)
                .outputFluids(GTMaterials.Lava.getFluid(1000))
                .EUt(16)
                .duration(200)
                .save(provider);
    }
}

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
        // EN: Approved Lote 4 LV recipe: Steam Oven + reduced double copper plates and tin single cables + 2 LV circuits + 1 firebox + 1 LV hull.
        // PT: Receita LV aprovada do Lote 4: Steam Oven + placas duplas de cobre e cabos simples de estanho reduzidos + 2 circuitos LV + 1 firebox + 1 hull LV.
        // ZH: 第4批已批准 LV 配方：蒸汽烘炉 + 减少双层铜板与单股锡线缆 + 2个LV电路 + 1个青铜火箱 + 1个LV外壳。
        VanillaRecipeHelper.addShapedRecipe(provider, true, GTNACORE.id("lava_furnace"),
                GTNALavaFurnace.LAVA_FURNACE.asStack(),
                "PFP",
                "COC",
                "THT",
                'P', new com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry(
                        TagPrefix.plateDouble, GTMaterials.Copper),
                'F', com.gregtechceu.gtceu.common.data.GTBlocks.FIREBOX_BRONZE.asStack(),
                'C', com.gregtechceu.gtceu.data.recipe.CustomTags.LV_CIRCUITS,
                'O', GTMultiMachines.STEAM_OVEN.asStack(),
                'T', new com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry(
                        TagPrefix.cableGtSingle, GTMaterials.Tin),
                'H', com.gregtechceu.gtceu.common.data.GTMachines.HULL[com.gregtechceu.gtceu.api.GTValues.LV].asStack());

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

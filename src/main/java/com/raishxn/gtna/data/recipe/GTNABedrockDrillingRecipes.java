package com.raishxn.gtna.data.recipe;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.data.recipes.FinishedRecipe;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNAGtoMegaRecipeTypes;
import com.raishxn.gtna.common.data.material.GodforgeChainMaterials;

import java.util.function.Consumer;

/**
 * Bedrock Drilling Rig (after GTO's bedrock_drilling_rig): Bedrockium mined from the bedrock, as GTNH mines it, beside
 * GTNA's mixed Bedrockium. Circuit {@code n} drills deeper: {@code 2^(n+1)} dust for {@code 2^n} Neutronium drill
 * heads,
 * each worn out one time in a thousand.
 */
public final class GTNABedrockDrillingRecipes {

    // EN: Eight depths instead of GTO's sixteen: at 2^9 dust a batch the rig already outruns the Godforge's appetite.
    // PT: Oito profundidades em vez das dezesseis do GTO: com 2^9 pós por lote a sonda já supera o consumo da Godforge.
    // ZH: 八个深度而非 GTO 的十六个：每批 2^9 粉时钻机已超过神之锻炉的需求。
    static final int DEPTHS = 8;
    /** Chance (of 10 000) that a drill head wears out, per head and batch. */
    static final int WEAR = 10;

    private GTNABedrockDrillingRecipes() {}

    public static void add(Consumer<FinishedRecipe> provider) {
        for (int n = 1; n <= DEPTHS; n++) {
            GTNAGtoMegaRecipeTypes.BEDROCK_DRILLING_RIG_RECIPES.recipeBuilder(GTNACORE.id("bedrock_dust_" + n))
                    .chancedInput(com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper
                            .get(TagPrefix.toolHeadDrill, GTMaterials.Neutronium, 1 << n), WEAR, 0)
                    .circuitMeta(n)
                    .outputItems(TagPrefix.dust, GodforgeChainMaterials.Bedrockium, 2 << n)
                    .duration(400).EUt(GTValues.VA[GTValues.UEV])
                    .save(provider);
        }
    }
}

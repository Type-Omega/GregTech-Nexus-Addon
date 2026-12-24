package com.raishxn.gtna.common.data;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;

import net.minecraft.world.level.ItemLike;

import static com.raishxn.gtna.api.registry.GTNARegistry.REGISTRATE;

/**
 * GTO's 3x3x3 Lava Furnace: converts cobblestone or stone into lava using LV-tier EU.
 */
public final class GTNALavaFurnace {

    public static final MultiblockMachineDefinition LAVA_FURNACE = REGISTRATE
            .multiblock("lava_furnace", WorkableElectricMultiblockMachine::new)
            .langValue("Lava Furnace")
            .rotationState(RotationState.ALL)
            .recipeType(GTNARecipeType.LAVA_FURNACE_RECIPES)
            .recipeModifier(GTRecipeModifiers.OC_NON_PERFECT)
            .appearanceBlock(GTBlocks.CASING_BRONZE_BRICKS)
            .pattern(com.raishxn.gtna.common.data.structure.Stage1Structure::lavaFurnacePattern)
            .shapeInfo(def -> com.raishxn.gtna.common.data.structure.Stage1Structure.preview("lava_furnace", def))
            .modelProperty(com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties.RECIPE_LOGIC_STATUS,
                    com.gregtechceu.gtceu.api.machine.trait.RecipeLogic.Status.IDLE)
            .model(com.gregtechceu.gtceu.common.data.models.GTMachineModels.createWorkableCasingMachineModel(
                    GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                    GTCEu.id("block/multiblock/steam_oven"))
                    .andThen(b -> b.addDynamicRenderer(
                            () -> new com.raishxn.gtna.client.renderer.machine.stage1.Stage1DynamicRenderer(
                                    "lava_furnace"))))
            .recoveryItems(
                    () -> new ItemLike[] { ChemicalHelper.get(TagPrefix.dustTiny, GTMaterials.Obsidian).getItem() })
            .register();

    private GTNALavaFurnace() {}

    public static void init() {}
}

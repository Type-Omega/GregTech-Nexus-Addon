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

import net.minecraft.network.chat.Component;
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
            .pattern(definition -> FactoryBlockPattern.start()
                    .aisle("CCC", "DDD", "DDD")
                    .aisle("CCC", "D D", "DMD")
                    .aisle("CCC", "DAD", "DDD")
                    .where('A', Predicates.controller(Predicates.blocks(definition.getBlock())))
                    .where('C', Predicates.blocks(GTBlocks.FIREBOX_BRONZE.get()))
                    .where('M', Predicates.abilities(PartAbility.MUFFLER))
                    .where('D', Predicates.blocks(GTBlocks.CASING_BRONZE_BRICKS.get())
                            .setMinGlobalLimited(6)
                            .or(Predicates.autoAbilities(definition.getRecipeTypes())))
                    .where(' ', Predicates.air())
                    .build())
            .workableCasingModel(GTCEu.id("block/casings/solid/machine_casing_bronze_plated_bricks"),
                    GTCEu.id("block/multiblock/steam_oven"))
            .recoveryItems(
                    () -> new ItemLike[] { ChemicalHelper.get(TagPrefix.dustTiny, GTMaterials.Obsidian).getItem() })
            .tooltips(
                    Component.translatable("gtna.machine.lava_furnace.tooltip.0"),
                    Component.translatable("gtna.machine.lava_furnace.tooltip.1"))
            .register();

    private GTNALavaFurnace() {}

    public static void init() {}
}

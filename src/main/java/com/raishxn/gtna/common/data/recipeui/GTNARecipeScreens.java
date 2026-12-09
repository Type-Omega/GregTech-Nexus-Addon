package com.raishxn.gtna.common.data.recipeui;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.utils.FormattingUtil;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNAGtoMegaRecipeTypes;
import com.raishxn.gtna.common.data.GTNANaquadahRecipeTypes;
import com.raishxn.gtna.common.data.GTNARecipeType;
import com.typeomega.lib.ui.IllustratedRecipeUI;
import com.typeomega.lib.ui.InfoLines;
import com.typeomega.lib.ui.PanelLayout;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Illustrated GTNH-style recipe screens (D-435) for the flagship GTNA recipe types:
 * D-528 megastructure types, Godforge / Plasma / Nano Forges, Void miners/drills, vapor deposition, sintering,
 * rare earth centrifuging, the Hyper Reactor,
 * Dyson, Naquadah Reactors, Artificial Star, and Hydraulic Manufacturing.
 */
public final class GTNARecipeScreens {

    private static final Map<GTRecipeType, PanelLayout> LAYOUTS = new LinkedHashMap<>();
    private static boolean initialized;

    private GTNARecipeScreens() {}

    public static Map<GTRecipeType, PanelLayout> layouts() {
        return Collections.unmodifiableMap(LAYOUTS);
    }

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;

        register(GTNAGtoMegaRecipeTypes.DISASSEMBLY_RECIPES, disassemblyLayout(), 0, (r, l) -> {});
        register(GTNAGtoMegaRecipeTypes.DIMENSIONALLY_TRANSCENDENT_SHOCK_RECIPES, dtShockLayout(), 0, (r, l) -> {});
        register(GTNAGtoMegaRecipeTypes.BEDROCK_DRILLING_RIG_RECIPES, bedrockDrillingLayout(), 0, (r, l) -> {});

        register(GTNARecipeType.GODFORGE_PLASMA_RECIPES, godforgePlasmaLayout(), 0, (r, l) -> {});
        register(GTNARecipeType.GODFORGE_MOLTEN_RECIPES, godforgeMoltenLayout(), 1, GTNARecipeScreens::tempLine);
        register(GTNARecipeType.PLASMA_FORGE_RECIPES, plasmaForgeLayout(), 1, GTNARecipeScreens::tempLine);
        register(GTNARecipeType.NANO_FORGE_RECIPES, nanoForgeLayout(), 1, GTNARecipeScreens::nanoTierLine);

        register(GTNARecipeType.ELECTRIC_VOID_MINING_RECIPES, electricVoidMiningLayout(), 0, (r, l) -> {});
        register(GTNARecipeType.VOID_FLUID_DRILLING_RECIPES, voidFluidDrillingLayout(), 2,
                GTNARecipeScreens::fluidDrillLines);

        register(GTNARecipeType.DYSON_SPHERE_RECIPES, dysonSphereLayout(), 0, (r, l) -> {});
        register(GTNANaquadahRecipeTypes.LARGE_NAQUADAH_REACTOR_RECIPES,
                naquadahLayout("large_naquadah_reactor"), 0, (r, l) -> {});
        register(GTNANaquadahRecipeTypes.NAQUADAH_HYPER_REACTOR_RECIPES,
                naquadahLayout("naquadah_hyper_reactor"), 0, (r, l) -> {});
        register(GTNARecipeType.ARTIFICIAL_STAR_RECIPES, artificialStarLayout(), 0, (r, l) -> {});
        register(GTNARecipeType.HYDRAULIC_MANUFACTURING, hydraulicLayout(), 0, (r, l) -> {});

        register(GTNARecipeType.CHEMICAL_VAPOR_DEPOSITION_RECIPES, vaporLayout("chemical_vapor_deposition"), 0,
                (r, l) -> {});
        register(GTNARecipeType.PHYSICAL_VAPOR_DEPOSITION_RECIPES, vaporLayout("physical_vapor_deposition"), 0,
                (r, l) -> {});
        register(GTNARecipeType.SINTERING_FURNACE_RECIPES, sinteringLayout(), 1, GTNARecipeScreens::tempLine);
        register(GTNARecipeType.RARE_EARTH_CENTRIFUGAL_RECIPES, rareEarthLayout(), 0, (r, l) -> {});
        register(GTNARecipeType.HYPER_REACTOR_RECIPES, hyperReactorLayout(), 0, (r, l) -> {});
    }

    private static void register(GTRecipeType type, PanelLayout layout, int extraLines,
                                 BiConsumer<GTRecipe, InfoLines> extra) {
        type.setRecipeUI(new IllustratedRecipeUI(type, layout, extraLines, extra));
        LAYOUTS.put(type, layout);
    }

    private static ResourceLocation art(String name) {
        return GTNACORE.id("textures/gui/recipe/" + name + ".png");
    }

    private static void grid(PanelLayout.Builder b, PanelLayout.Kind kind, PanelLayout.Role role,
                             int x0, int y0, int cols, int rows) {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                b.slot(kind, role, x0 + 18 * c, y0 + 18 * r);
            }
        }
    }

    private static void tempLine(GTRecipe recipe, InfoLines lines) {
        int temp = recipe.data.getInt("ebf_temp");
        if (temp > 0) {
            lines.line(Component.translatable("gtceu.recipe.temperature", FormattingUtil.formatTemperature(temp)));
        }
    }

    private static void nanoTierLine(GTRecipe recipe, InfoLines lines) {
        int tier = recipe.data.getInt("nano_forge_tier");
        if (tier > 0) {
            lines.line(Component.translatable("gtna.recipe.nano_forge_tier", tier));
        }
    }

    private static void fluidDrillLines(GTRecipe recipe, InfoLines lines) {
        String origin = recipe.data.getString("gtna_fluid_origin");
        if (!origin.isEmpty()) {
            lines.line(Component.translatable("gtna.fluid.recipe.origin", origin));
        }
        String remote = recipe.data.getString("gtna_fluid_remote_upgrade");
        if (!remote.isEmpty()) {
            lines.line(Component.translatable("gtna.fluid.recipe.remote", remote.toUpperCase(Locale.ROOT)));
        }
    }

    private static PanelLayout disassemblyLayout() {
        var b = PanelLayout.builder(184, 92).art(art("disassembly"))
                .item(PanelLayout.Role.INPUT, 4, 37)
                .mark("flow_right", 22, 10, 48, 68);
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.OUTPUT, 70, 10, 4, 4);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.OUTPUT, 162, 10, 1, 4);
        return b.build();
    }

    private static PanelLayout dtShockLayout() {
        var b = PanelLayout.builder(196, 80).art(art("dimensionally_transcendent_shock"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 13, 3, 3);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT, 60, 13, 2, 3);
        return b.mark("flow_right", 96, 14, 78, 52)
                .item(PanelLayout.Role.OUTPUT, 174, 21)
                .fluid(PanelLayout.Role.OUTPUT, 174, 41)
                .build();
    }

    private static PanelLayout bedrockDrillingLayout() {
        return PanelLayout.builder(160, 80).art(art("bedrock_drilling_rig"))
                .item(PanelLayout.Role.INPUT, 4, 21)
                .item(PanelLayout.Role.INPUT, 4, 41)
                .mark("flow_right", 22, 18, 116, 44)
                .item(PanelLayout.Role.OUTPUT, 138, 31)
                .build();
    }

    private static PanelLayout godforgePlasmaLayout() {
        return PanelLayout.builder(160, 80).art(art("godforge_plasma"))
                .item(PanelLayout.Role.INPUT, 4, 21)
                .fluid(PanelLayout.Role.INPUT, 4, 41)
                .mark("flow_right", 22, 18, 116, 44)
                .fluid(PanelLayout.Role.OUTPUT, 138, 31)
                .build();
    }

    private static PanelLayout godforgeMoltenLayout() {
        var b = PanelLayout.builder(180, 80).art(art("godforge_molten"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 4, 2, 3);
        b.fluid(PanelLayout.Role.INPUT, 22, 60)
                .mark("flow_right", 40, 8, 80, 64);
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.OUTPUT, 120, 13, 2, 3);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.OUTPUT, 158, 22, 1, 2);
        return b.build();
    }

    private static PanelLayout plasmaForgeLayout() {
        var b = PanelLayout.builder(196, 88).art(art("plasma_forge"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 17, 3, 3);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT, 60, 17, 2, 3);
        b.mark("flow_right", 96, 18, 60, 52);
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.OUTPUT, 156, 25, 1, 2);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.OUTPUT, 174, 25, 1, 2);
        return b.build();
    }

    private static PanelLayout nanoForgeLayout() {
        var b = PanelLayout.builder(160, 80).art(art("nano_forge"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 13, 2, 3);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT, 42, 13, 1, 3);
        return b.mark("flow_right", 60, 14, 78, 52)
                .item(PanelLayout.Role.OUTPUT, 138, 31)
                .build();
    }

    private static PanelLayout electricVoidMiningLayout() {
        var b = PanelLayout.builder(160, 80).art(art("electric_void_mining"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 4, 1, 3);
        b.fluid(PanelLayout.Role.INPUT, 4, 60)
                .mark("flow_right", 22, 8, 80, 64);
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.OUTPUT, 102, 13, 3, 3);
        return b.build();
    }

    private static PanelLayout voidFluidDrillingLayout() {
        var b = PanelLayout.builder(160, 80).art(art("void_fluid_drilling"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 13, 1, 3);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT, 22, 22, 1, 2);
        return b.mark("flow_right", 40, 20, 98, 40)
                .fluid(PanelLayout.Role.OUTPUT, 138, 31)
                .build();
    }

    private static PanelLayout dysonSphereLayout() {
        return PanelLayout.builder(160, 80).art(art("dyson_sphere"))
                .item(PanelLayout.Role.INPUT, 4, 31)
                .mark("flow_right", 22, 28, 66, 24)
                .build();
    }

    private static PanelLayout naquadahLayout(String artName) {
        return PanelLayout.builder(160, 80).art(art(artName))
                .fluid(PanelLayout.Role.INPUT, 4, 21)
                .fluid(PanelLayout.Role.INPUT, 4, 41)
                .mark("flow_right", 22, 20, 52, 40)
                .build();
    }

    private static PanelLayout artificialStarLayout() {
        return PanelLayout.builder(160, 80).art(art("annihilate_generator"))
                .item(PanelLayout.Role.INPUT, 4, 31)
                .mark("flow_right", 22, 28, 116, 24)
                .item(PanelLayout.Role.OUTPUT, 138, 31)
                .build();
    }

    private static PanelLayout vaporLayout(String artName) {
        var b = PanelLayout.builder(160, 80).art(art(artName));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 13, 1, 3);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT, 22, 13, 1, 3);
        return b.mark("flow_right", 40, 14, 98, 52)
                .item(PanelLayout.Role.OUTPUT, 138, 22)
                .fluid(PanelLayout.Role.OUTPUT, 138, 40)
                .build();
    }

    private static PanelLayout sinteringLayout() {
        var b = PanelLayout.builder(160, 80).art(art("sintering_furnace"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 22, 2, 2);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT, 42, 13, 1, 3);
        return b.mark("flow_right", 60, 14, 78, 52)
                .item(PanelLayout.Role.OUTPUT, 138, 31)
                .build();
    }

    private static PanelLayout rareEarthLayout() {
        var b = PanelLayout.builder(196, 80).art(art("rare_earth_centrifugal"))
                .item(PanelLayout.Role.INPUT, 4, 21)
                .fluid(PanelLayout.Role.INPUT, 4, 41)
                .mark("flow_right", 22, 14, 38, 52);
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.OUTPUT, 60, 13, 6, 3);
        return b.fluid(PanelLayout.Role.OUTPUT, 174, 31).build();
    }

    private static PanelLayout hyperReactorLayout() {
        return PanelLayout.builder(160, 80).art(art("hyper_reactor"))
                .fluid(PanelLayout.Role.INPUT, 4, 21)
                .fluid(PanelLayout.Role.INPUT, 4, 41)
                .mark("flow_right", 22, 20, 48, 40)
                .build();
    }

    private static PanelLayout hydraulicLayout() {
        var b = PanelLayout.builder(180, 80).art(art("hydraulic_manufacturing"));
        grid(b, PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT, 4, 13, 3, 3);
        grid(b, PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT, 60, 13, 1, 3);
        return b.mark("flow_right", 78, 8, 78, 64)
                .item(PanelLayout.Role.OUTPUT, 156, 4)
                .item(PanelLayout.Role.OUTPUT, 156, 24)
                .fluid(PanelLayout.Role.OUTPUT, 156, 48)
                .build();
    }
}

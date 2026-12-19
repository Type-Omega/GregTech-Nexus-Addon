package com.raishxn.gtna.common.data.tooltip;

import com.gregtechceu.gtceu.api.GTValues;

import net.minecraft.network.chat.Component;

import com.raishxn.gtna.common.data.DysonSphereData;
import com.raishxn.gtna.common.machine.multiblock.electric.AnalysisAndResearchCenterMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.FuelCellGeneratorMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.GTNALargeTurbineMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.HyperReactorMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.InfinityFluidDrillMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.PCBFactoryMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.SupercomputingCenterMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.space.SpaceElevatorMachine;
import com.raishxn.gtna.common.machine.multiblock.energy.GeneratorArrayMachine;
import com.raishxn.gtna.common.machine.multiblock.energy.IndustrialSlaughterhouse;
import com.raishxn.gtna.common.machine.multiblock.noenergy.BrickKilnMachine;
import com.raishxn.gtna.common.machine.multiblock.noenergy.LeapForwardBlastFurnace;
import com.raishxn.gtna.common.machine.multiblock.noenergy.ThermalPowerPumpMachine;
import com.raishxn.gtna.common.machine.multiblock.steam.LargeSteamSolarBoilerMachine;
import com.raishxn.gtna.common.machine.multiblock.steam.LargeSteamStorageTank;
import com.typeomega.lib.tooltip.MultiblockTooltipBuilder;
import com.typeomega.lib.tooltip.TooltipIcon;
import com.typeomega.lib.tooltip.TooltipTheme;

import java.util.List;

import static com.raishxn.gtna.common.data.tooltip.Fmt.num;
import static com.raishxn.gtna.common.data.tooltip.Fmt.pct;
import static com.raishxn.gtna.common.data.tooltip.Fmt.seconds;
import static com.raishxn.gtna.common.data.tooltip.Fmt.times;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.finish;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.own;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.shared;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.start;
import static com.raishxn.gtna.common.data.tooltip.HatchTooltips.tier;
import static com.typeomega.lib.tooltip.TooltipArg.bonus;
import static com.typeomega.lib.tooltip.TooltipArg.eu;
import static com.typeomega.lib.tooltip.TooltipArg.fluid;
import static com.typeomega.lib.tooltip.TooltipArg.malus;
import static com.typeomega.lib.tooltip.TooltipArg.parallels;
import static com.typeomega.lib.tooltip.TooltipArg.perfectOverclock;
import static com.typeomega.lib.tooltip.TooltipArg.time;
import static com.typeomega.lib.tooltip.TooltipArg.value;

/**
 * GTOCore generators, turbines, primitive machines, storage, research and space ports: mechanics read from the GTNA
 * classes, text of GTNA's own.
 */
final class GtoMiscTooltips {

    private GtoMiscTooltips() {}

    static void register() {
        GTNATooltips.register("hyper_reactor", TooltipTheme.THERMAL, () -> hyper("hyper_reactor"));
        GTNATooltips.register("advanced_hyper_reactor", TooltipTheme.MEGA, () -> hyper("advanced_hyper_reactor"));
        GTNATooltips.register("annihilate_generator", TooltipTheme.MEGA, GtoMiscTooltips::artificialStar);
        GTNATooltips.register("fuel_cell_generator", TooltipTheme.ELECTRIC, GtoMiscTooltips::fuelCell);
        GTNATooltips.register("generator_array", TooltipTheme.ELECTRIC, GtoMiscTooltips::generatorArray);
        GTNATooltips.register("rocket_large_turbine", TooltipTheme.THERMAL, () -> turbine("rocket_large_turbine",
                GTNALargeTurbineMachine.ROCKET_TIER, GTNALargeTurbineMachine.SPECIAL_OUTPUT));
        GTNATooltips.register("supercritical_steam_turbine", TooltipTheme.STEAM,
                () -> turbine("supercritical_steam_turbine", GTNALargeTurbineMachine.SUPERCRITICAL_TIER,
                        GTNALargeTurbineMachine.NORMAL_OUTPUT));
        GTNATooltips.register("lightning_rod", TooltipTheme.ELECTRIC, () -> plain("lightning_rod", "bolt"));
        GTNATooltips.register("dyson_sphere_launch_silo", TooltipTheme.MEGA, GtoMiscTooltips::launchSilo);
        GTNATooltips.register("dyson_sphere_receiving_station", TooltipTheme.MEGA, GtoMiscTooltips::receivingStation);
        GTNATooltips.register("thermal_power_pump", TooltipTheme.STEAM, GtoMiscTooltips::thermalPump);
        GTNATooltips.register("liquefaction_furnace", TooltipTheme.THERMAL, GtoMiscTooltips::liquefaction);
        GTNATooltips.register("lava_furnace", TooltipTheme.THERMAL, () -> plain("lava_furnace", "conversion"));
        GTNATooltips.register("brick_kiln", TooltipTheme.THERMAL, GtoMiscTooltips::brickKiln);
        GTNATooltips.register("primitive_distillation_tower", TooltipTheme.STEAM, GtoMiscTooltips::distillation);
        GTNATooltips.register("void_miner_steam_gate_aged", TooltipTheme.STEAM, GtoMiscTooltips::steamVoidMiner);
        GTNATooltips.register("leap_forward_one_blast_furnace", TooltipTheme.THERMAL, GtoMiscTooltips::leapForward);
        GTNATooltips.register("large_steam_solar_boiler", TooltipTheme.STEAM, GtoMiscTooltips::solarBoiler);
        GTNATooltips.register("large_steam_storage_tank", TooltipTheme.STEAM, GtoMiscTooltips::storageTank);
        GTNATooltips.register("me_storage", TooltipTheme.ELECTRIC, GtoMiscTooltips::meStorage);
        GTNATooltips.register("nexus_molecular_forge", TooltipTheme.MEGA, GtoMiscTooltips::molecularForge);
        GTNATooltips.register("infinity_fluid_drilling_rig", TooltipTheme.ELECTRIC, GtoMiscTooltips::infinityDrill);
        GTNATooltips.register("industrial_slaughterhouse", TooltipTheme.BIO, GtoMiscTooltips::slaughterhouse);
        GTNATooltips.register("pcb_factory", TooltipTheme.ELECTRIC, GtoMiscTooltips::pcbFactory);
        GTNATooltips.register("space_elevator", TooltipTheme.MEGA, GtoMiscTooltips::spaceElevator);
        GTNATooltips.register("assembler_module", TooltipTheme.MEGA, () -> spaceModule("assembler_module"));
        GTNATooltips.register("resource_collection_module", TooltipTheme.MEGA,
                () -> spaceModule("resource_collection_module"));
        GTNATooltips.register("space_probe_surface_reception", TooltipTheme.MEGA,
                () -> plain("space_probe_surface_reception", "space", "sky"));
        GTNATooltips.register("supercomputing_center", TooltipTheme.ELECTRIC, GtoMiscTooltips::supercomputer);
        GTNATooltips.register("data_center", TooltipTheme.ELECTRIC, GtoMiscTooltips::dataCenter);
        GTNATooltips.register("analysis_and_research_center", TooltipTheme.ELECTRIC, GtoMiscTooltips::analysisCenter);
    }

    private static MultiblockTooltipBuilder begin(String id) {
        return start(id).line(own(id, "purpose")).section(TooltipIcon.PARALLELS, shared("sec.operation"));
    }

    private static MultiblockTooltipBuilder lines(MultiblockTooltipBuilder b, String id, String... keys) {
        for (String key : keys) b.line(own(id, key));
        return b;
    }

    private static MultiblockTooltipBuilder hatches(MultiblockTooltipBuilder b, String id) {
        HatchTooltips.special(b, id);
        if (!HatchTooltips.abilities(id).contains("thread_hatch")) b.line(shared("mega.one_recipe"));
        return b;
    }

    /** Machine whose own lines are enough, plus its hatches and the standard overclock. */
    private static List<Component> plain(String id, String... keys) {
        var b = lines(begin(id), id, keys);
        hatches(b, id);
        HatchTooltips.standardOc(b);
        return finish(b, id);
    }

    private static List<Component> hyper(String id) {
        var b = begin(id).line(shared("hyper.booster"))
                .line(shared("hyper.best"))
                .line(own("naquadah_hyper_reactor", "parallel"))
                .line(own("naquadah_hyper_reactor", "scale"))
                .warning(own("naquadah_hyper_reactor", "consumed"))
                .line(own("naquadah_hyper_reactor", "unboosted"))
                .line(own("naquadah_hyper_reactor", "default"), value(HyperReactorMachine.DEFAULT_BOOST + "x"))
                .line(shared("oc.generator"))
                .warning(shared("hyper.pack"));
        return finish(b, id);
    }

    private static List<Component> artificialStar() {
        String id = "annihilate_generator";
        var b = begin(id).line(own(id, "overclock"), perfectOverclock(times(4)), eu(times(4)))
                .line(own(id, "limit"))
                .line(own(id, "output"));
        return finish(b, id);
    }

    private static List<Component> fuelCell() {
        String id = "fuel_cell_generator";
        var b = begin(id).line(own(id, "absorption"))
                .line(own(id, "decay"))
                .line(own(id, "recovery"), fluid(num(FuelCellGeneratorMachine.RECOVERY_WATER) + " mB"),
                        bonus(pct(FuelCellGeneratorMachine.DECAY_RECOVERY)))
                .line(own(id, "transfer"))
                .line(own(id, "release"), parallels(FuelCellGeneratorMachine.MAX_RELEASE_PARALLEL))
                .warning(own(id, "membrane"), malus(pct(FuelCellGeneratorMachine.MEMBRANE_DAMAGE_CHANCE)))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }

    private static List<Component> generatorArray() {
        String id = "generator_array";
        var b = begin(id).line(own(id, "generators"), parallels(GeneratorArrayMachine.MAX_GENERATORS))
                .line(own(id, "budget"), bonus(times(GeneratorArrayMachine.OUTPUT_MULTIPLIER)))
                .line(own(id, "parallel"))
                .line(own(id, "wireless"), malus(GeneratorArrayMachine.WIRELESS_LOSS_PERCENT + "%"))
                .line(shared("oc.generator"));
        return finish(b, id);
    }

    private static List<Component> turbine(String id, int tier, double output) {
        var b = begin(id).line(shared("turbine.base"), eu(num((long) (GTValues.V[tier] * output)) + " EU/t"),
                eu(tier(tier)), bonus(times(output)))
                .line(shared("turbine.cap"))
                .line(shared("turbine.parallel"))
                .line(shared("turbine.efficiency"))
                .warning(shared("turbine.rotor"))
                .line(shared("turbine.module"), bonus(times(GTNALargeTurbineMachine.MODULE_OUTPUT)),
                        bonus(pct(GTNALargeTurbineMachine.MODULE_EFFICIENCY - 1)),
                        malus(times(GTNALargeTurbineMachine.MODULE_DAMAGE)))
                .line(shared("turbine.high_speed"), bonus(times(GTNALargeTurbineMachine.HIGH_SPEED_OUTPUT_MULTIPLIER)),
                        malus(GTNALargeTurbineMachine.HIGH_SPEED_ROTOR_DAMAGE),
                        malus(times(GTNALargeTurbineMachine.HIGH_SPEED_MACHINE_FAULT)))
                .warning(shared("turbine.voids"))
                .warning(shared("turbine.not_ported"));
        return finish(b, id);
    }

    private static List<Component> launchSilo() {
        String id = "dyson_sphere_launch_silo";
        var b = lines(begin(id), id, "surface", "time", "module", "repair")
                .line(own(id, "max"), value(num(DysonSphereData.MAX_MODULES)))
                .line(shared("dyson.distance"));
        return finish(b, id);
    }

    private static List<Component> receivingStation() {
        String id = "dyson_sphere_receiving_station";
        var b = lines(begin(id), id, "output", "cwu", "helium", "one", "damage", "loss")
                .line(shared("dyson.distance"))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }

    private static List<Component> thermalPump() {
        String id = "thermal_power_pump";
        var b = lines(begin(id), id, "biome", "formula")
                .line(own(id, "rain"))
                .line(own(id, "cycle"), time(seconds(ThermalPowerPumpMachine.CYCLE_TICKS)))
                .warning(own(id, "nether"))
                .line(own(id, "no_energy"));
        return finish(b, id);
    }

    private static List<Component> liquefaction() {
        String id = "liquefaction_furnace";
        var b = begin(id);
        MegaTooltips.heat(b);
        lines(b, id, "module");
        hatches(b, id);
        HatchTooltips.standardOc(b);
        return finish(b, id);
    }

    private static List<Component> brickKiln() {
        String id = "brick_kiln";
        var b = begin(id).line(own(id, "parallel"), parallels(BrickKilnMachine.MAX_PARALLEL))
                .line(own(id, "no_energy"))
                .line(shared("oc.none"));
        return finish(b, id);
    }

    private static List<Component> distillation() {
        String id = "primitive_distillation_tower";
        var b = lines(begin(id), id, "steam", "layers", "no_energy");
        return finish(b, id);
    }

    private static List<Component> steamVoidMiner() {
        String id = "void_miner_steam_gate_aged";
        var b = lines(begin(id), id, "ores", "boosts", "cost", "fluid", "config");
        return finish(b, id);
    }

    private static List<Component> leapForward() {
        String id = "leap_forward_one_blast_furnace";
        var b = begin(id).line(own(id, "parallel"), parallels(LeapForwardBlastFurnace.BASE_PARALLEL),
                parallels(num(LeapForwardBlastFurnace.MAX_PARALLEL_CAP)))
                .line(own(id, "time"), time(seconds(LeapForwardBlastFurnace.BASE_TICKS)),
                        time(seconds(LeapForwardBlastFurnace.TICKS_PER_LAYER)))
                .line(own(id, "layers"))
                .line(own(id, "no_energy"));
        return finish(b, id);
    }

    private static List<Component> solarBoiler() {
        String id = "large_steam_solar_boiler";
        int waterPerCell = (int) Math.ceil(
                (double) com.raishxn.gtna.config.ConfigHolder.INSTANCE.machines.solarBoilerSteamPerCell /
                        com.gregtechceu.gtceu.config.ConfigHolder.INSTANCE.machines.largeBoilers.steamPerWater);
        var b = begin(id).line(own(id, "cells"))
                .line(own(id, "water"), fluid(waterPerCell + " mB/s"))
                .line(own(id, "hatches"))
                .line(own(id, "size"), value(LargeSteamSolarBoilerMachine.MAX_SIDE),
                        value(LargeSteamSolarBoilerMachine.MAX_BACK))
                .warning(own(id, "night"))
                .line(own(id, "cycle"), time(seconds(LargeSteamSolarBoilerMachine.TICK_INTERVAL)));
        return finish(b, id);
    }

    private static List<Component> storageTank() {
        String id = "large_steam_storage_tank";
        var b = begin(id).line(own(id, "capacity"), fluid(num(LargeSteamStorageTank.CAPACITY) + " mB"))
                .line(own(id, "steam_only"));
        return finish(b, id);
    }

    private static List<Component> meStorage() {
        String id = "me_storage";
        var b = lines(begin(id), id, "sections", "access")
                .line(own(id, "infinite"), value("1 TB"))
                .warning(own(id, "one_access"));
        return finish(b, id);
    }

    private static List<Component> molecularForge() {
        String id = "nexus_molecular_forge";
        var b = lines(begin(id), id, "queue", "batch", "free", "power", "parallel");
        return finish(b, id);
    }

    private static List<Component> infinityDrill() {
        String id = "infinity_fluid_drilling_rig";
        var b = begin(id).line(own(id, "depletion"))
                .line(own(id, "yield"), bonus(InfinityFluidDrillMachine.BASIS + "x"),
                        eu(tier(InfinityFluidDrillMachine.RIG_TIER)))
                .line(own(id, "overclock"), eu(tier(InfinityFluidDrillMachine.RIG_TIER)))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }

    private static List<Component> slaughterhouse() {
        String id = "industrial_slaughterhouse";
        var b = begin(id).line(own(id, "modes"))
                .line(own(id, "passive"), value(tier(IndustrialSlaughterhouse.PASSIVE_TIER)),
                        value(IndustrialSlaughterhouse.PASSIVE_BASE))
                .line(own(id, "hostile"), value(tier(IndustrialSlaughterhouse.HOSTILE_TIER)),
                        value(IndustrialSlaughterhouse.HOSTILE_BASE))
                .line(own(id, "boss"), value(tier(IndustrialSlaughterhouse.BOSS_TIER)),
                        value(IndustrialSlaughterhouse.BOSS_BASE))
                .line(own(id, "dragon"), value(tier(IndustrialSlaughterhouse.DRAGON_TIER)),
                        value(IndustrialSlaughterhouse.DRAGON_BASE))
                .line(own(id, "loops"))
                .warning(own(id, "low_tier"));
        hatches(b, id);
        return finish(b, id);
    }

    private static List<Component> pcbFactory() {
        String id = "pcb_factory";
        var b = begin(id).line(own(id, "tiers"))
                .line(own(id, "caps"), eu(num(PCBFactoryMachine.TIER_1_MAX_EUT) + " EU/t"),
                        eu(num(PCBFactoryMachine.TIER_2_MAX_EUT) + " EU/t"))
                .warning(own(id, "not_ported"));
        hatches(b, id);
        HatchTooltips.standardOc(b);
        return finish(b, id);
    }

    private static List<Component> spaceElevator() {
        String id = "space_elevator";
        var b = begin(id).line(own(id, "tier"))
                .line(own(id, "upkeep"), time(SpaceElevatorMachine.CYCLE_TICKS + " ticks"),
                        value(SpaceElevatorMachine.CWU_PER_TIER))
                .line(own(id, "spools"), value(SpaceElevatorMachine.MAX_SPOOLS))
                .line(own(id, "slots"))
                .line(own(id, "power"))
                .warning(own(id, "same_mk"))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }

    private static List<Component> spaceModule(String id) {
        var b = begin(id).line(shared("space.parallel"))
                .line(shared("space.time"))
                .warning(shared("space.running"));
        if (id.equals("assembler_module")) b.warning(own(id, "gate"));
        return finish(b, id);
    }

    private static List<Component> supercomputer() {
        String id = "supercomputing_center";
        var b = lines(begin(id), id, "tiers", "mainframe")
                .line(own(id, "cycle"), time(SupercomputingCenterMachine.CYCLE + " ticks"))
                .line(own(id, "cooling"))
                .warning(own(id, "damage"))
                .line(own(id, "decay"))
                .warning(own(id, "match"))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }

    private static List<Component> dataCenter() {
        String id = "data_center";
        var b = lines(begin(id), id, "share", "chain", "cooling", "power");
        return finish(b, id);
    }

    private static List<Component> analysisCenter() {
        String id = "analysis_and_research_center";
        var b = begin(id).line(own(id, "modes"))
                .line(own(id, "computation"))
                .line(own(id, "one_output"), value(num(AnalysisAndResearchCenterMachine.CHANCE_SCALE)))
                .warning(own(id, "not_ported"));
        HatchTooltips.standardOc(b);
        return finish(b, id);
    }
}

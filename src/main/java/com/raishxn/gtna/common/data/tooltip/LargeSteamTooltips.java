package com.raishxn.gtna.common.data.tooltip;

import com.gregtechceu.gtceu.api.GTValues;

import net.minecraft.network.chat.Component;

import com.raishxn.gtna.common.machine.multiMachineBase.SteamMultiMachineBase;
import com.raishxn.gtna.common.machine.multiblock.steam.LargeSteamCircuitAssembler;
import com.raishxn.gtna.common.machine.multiblock.steam.LargeSteamSpecs;
import com.typeomega.lib.tooltip.MultiblockTooltipBuilder;
import com.typeomega.lib.tooltip.TooltipArg;
import com.typeomega.lib.tooltip.TooltipIcon;
import com.typeomega.lib.tooltip.TooltipTheme;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.balanced;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.finish;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.own;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.shared;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.start;
import static com.typeomega.lib.tooltip.TooltipArg.bonus;
import static com.typeomega.lib.tooltip.TooltipArg.configurable;
import static com.typeomega.lib.tooltip.TooltipArg.efficiency;
import static com.typeomega.lib.tooltip.TooltipArg.highlight;
import static com.typeomega.lib.tooltip.TooltipArg.lock;
import static com.typeomega.lib.tooltip.TooltipArg.malus;
import static com.typeomega.lib.tooltip.TooltipArg.speed;
import static com.typeomega.lib.tooltip.TooltipArg.steam;
import static com.typeomega.lib.tooltip.TooltipArg.tier;
import static com.typeomega.lib.tooltip.TooltipArg.value;

/**
 * Large steam multiblocks ported from GT: Not Leisure. The lines start from GTNL's ("N% faster than single-block
 * machines of the same tier", "Can process up to N items at once", the high-pressure rule), with GTNA's numbers from
 * {@link LargeSteamSpecs} (GTNL parity) and the steam balance of the pack.
 */
final class LargeSteamTooltips {

    // EN: GTCEu runs a bronze single-block steam machine at twice the recipe time (SimpleSteamMachine), and the
    // EN: high-pressure ones at the recipe time; both halve again in a steel multiblock, so the ratio is 2 / d.
    // PT: O GTCEu roda a máquina a vapor de bloco único de bronze no dobro do tempo da receita (SimpleSteamMachine)
    // PT: e a de alta pressão no tempo da receita; as duas caem pela metade numa multi de aço, então a razão é 2 / d.
    // ZH: GTCEu 的青铜单方块蒸汽机以配方时间的两倍运行（SimpleSteamMachine），高压版以配方时间运行；
    // ZH: 钢制多方块同样再减半，所以比例为 2 / d。
    static final double SINGLE_BLOCK_DURATION = 2.0;

    private LargeSteamTooltips() {}

    static void register() {
        // Machines with a GTCEu steam single block compare against it, the others against the recipe time.
        adjustable("large_steam_crusher", "macerator", LargeSteamSpecs.CRUSHER, true);
        adjustable("large_steam_furnace", "furnace", LargeSteamSpecs.FURNACE, true);
        adjustable("large_steam_alloy_smelter", "alloy_smelter", LargeSteamSpecs.ALLOY_SMELTER, true);
        adjustable("large_steam_hammer", "forge_hammer", LargeSteamSpecs.HAMMER, true);
        adjustable("large_steam_compressor", "compressor", LargeSteamSpecs.COMPRESSOR, true);
        adjustable("large_steam_extractor", "extractor", LargeSteamSpecs.EXTRACTOR, true);
        adjustable("large_steam_ore_washer", "ore_washer", LargeSteamSpecs.ORE_WASHER, false, "water");
        adjustable("large_steam_mixer", "mixer", LargeSteamSpecs.MIXER, false, "hv_mode");
        adjustable("large_steam_centrifuge", "centrifuge", LargeSteamSpecs.CENTRIFUGE, false);
        adjustable("large_steam_thermal_centrifuge", "thermal_centrifuge", LargeSteamSpecs.THERMAL_CENTRIFUGE,
                false);
        adjustable("large_steam_bath", "chemical_bath", LargeSteamSpecs.BATH, false);
        adjustable("large_steam_lathe", "lathe", LargeSteamSpecs.LATHE, false);
        adjustable("large_steam_cutting", "cutter", LargeSteamSpecs.CUTTING, false);
        adjustable("large_steam_bending", "bender", LargeSteamSpecs.BENDING, false);
        adjustable("large_steam_extruder", "extruder", LargeSteamSpecs.EXTRUDER, false);
        adjustable("large_steam_wiremill", "wiremill", LargeSteamSpecs.WIREMILL, false);
        adjustable("large_steam_sifter", "sifter", LargeSteamSpecs.SIFTER, false);
        adjustable("large_steam_forming_press", "forming_press", LargeSteamSpecs.FORMING_PRESS, false);
        GTNATooltips.register("large_steam_circuit_assembler", TooltipTheme.STEAM,
                LargeSteamTooltips::circuitAssembler);
    }

    private static void adjustable(String id, String type, LargeSteamSpecs.Spec spec, boolean hasSingleBlock,
                                   String... extraLines) {
        GTNATooltips.register(id, TooltipTheme.STEAM, () -> {
            var b = start(type).line(own(id, "purpose"));
            double reference = hasSingleBlock ? SINGLE_BLOCK_DURATION : 1.0;
            double bronze = spec.durationMultiplier(LargeSteamSpecs.BRONZE);
            boolean faster = reference / bronze > 1;
            b.line(shared(hasSingleBlock ? "steam.faster" : faster ? "steam.faster_recipe" : "steam.slower_recipe"),
                    balanced(LargeSteamTooltips::percent,
                            v -> Math.abs(reference / v.duration(bronze) - 1)));
            b.section(TooltipIcon.STEAM, shared("sec.steam"));
            specLines(b, spec);
            b.line(shared("steam.parallel.buttons"), configurable("[+]"), configurable("[-]"));
            for (String extra : extraLines) b.line(own(id, extra));
            return finish(rules(b.section(TooltipIcon.WARNING, shared("sec.limits"),
                    net.minecraft.ChatFormatting.RED)), id);
        });
    }

    /** Parallel, EU and recipe tier in bronze and steel, and the steam overclock: all read from the spec. */
    static MultiblockTooltipBuilder specLines(MultiblockTooltipBuilder b, LargeSteamSpecs.Spec spec) {
        int bronze = LargeSteamSpecs.BRONZE, steel = LargeSteamSpecs.STEEL;
        b.line(shared("steam.parallel.tiers"), parallels(spec.parallelCap(bronze)),
                parallels(spec.parallelCap(steel)));
        b.line(shared("steam.eu"), efficiency(times(spec.euMultiplier(bronze))),
                efficiency(times(spec.euMultiplier(steel))));
        if (spec.bronzeTier() < GTValues.MAX) {
            recipeTier(b, spec.recipeTier(bronze), spec.recipeTier(steel));
        }
        if (spec.overclock()) {
            b.line(shared("steam.overclock"), configurable(String.valueOf(LargeSteamSpecs.MAX_STEAM_OVERCLOCK)),
                    speed(times(1 / SteamMultiMachineBase.overclockDuration(1))),
                    steam(times(SteamMultiMachineBase.overclockEu(1))));
        }
        return b;
    }

    // EN: one line when bronze and steel share the cap ("up to HV in bronze and HV in steel" read as a typo).
    // PT: uma linha só quando bronze e aço têm o mesmo limite ("HV no bronze e HV no aço" parecia erro).
    // ZH: 青铜与钢上限相同时只显示一行。
    private static void recipeTier(MultiblockTooltipBuilder b, int bronzeTier, int steelTier) {
        if (bronzeTier == steelTier) b.line(shared("steam.recipe_tier.same"), tier(bronzeTier));
        else b.line(shared("steam.recipe_tier"), tier(bronzeTier), tier(steelTier));
    }

    private static List<Component> circuitAssembler() {
        String id = "large_steam_circuit_assembler";
        var b = start("circuit_assembler")
                .line(own(id, "purpose"))
                .line(own(id, "lock"), lock(LargeSteamCircuitAssembler.ENGRAVING_NEEDED),
                        highlight(Component.translatable("gtna.machine." + id + ".engrave_circuit")))
                .section(TooltipIcon.STEAM, shared("sec.steam"))
                .line(own(id, "parallel"), parallels(LargeSteamCircuitAssembler.MAX_PARALLELS))
                .line(shared("steam.eu"), efficiency(times(LargeSteamSpecs.CIRCUIT_ASSEMBLER.euMultiplier(1))),
                        efficiency(times(LargeSteamSpecs.CIRCUIT_ASSEMBLER.euMultiplier(2))));
        recipeTier(b, LargeSteamSpecs.CIRCUIT_ASSEMBLER.bronzeTier(), LargeSteamSpecs.CIRCUIT_ASSEMBLER.steelTier());
        b.line(shared("steam.overclock"), configurable(String.valueOf(LargeSteamSpecs.MAX_STEAM_OVERCLOCK)),
                        speed(times(1 / SteamMultiMachineBase.overclockDuration(1))),
                        steam(times(SteamMultiMachineBase.overclockEu(1))))
                .line(own(id, "multiply"), bonus(times(LargeSteamCircuitAssembler.OUTPUT_MULTIPLIER)),
                        malus(times(LargeSteamCircuitAssembler.DURATION_MULTIPLIER)))
                .section(TooltipIcon.WARNING, shared("sec.limits"), net.minecraft.ChatFormatting.RED);
        return finish(rules(b), id);
    }

    /** High pressure and the steam hatch, shared by every large steam multiblock. */
    static MultiblockTooltipBuilder rules(MultiblockTooltipBuilder b) {
        return b.line(shared("steam.high_pressure"), highlight(shared("steam.steel")),
                speed(times(1 / SteamMultiMachineBase.HIGH_PRESSURE_DURATION_MULTIPLIER)),
                steam(times(SteamMultiMachineBase.HIGH_PRESSURE_CONVERSION_MULTIPLIER)))
                .line(shared("steam.hatch"), value(1));
    }

    static Component parallels(int base) {
        return TooltipArg.parallels(balanced(n -> NumberFormat.getIntegerInstance(Locale.ROOT).format((long) n),
                v -> v.parallels(base)));
    }

    static String percent(double fraction) {
        return Math.round(fraction * 100) + "%";
    }

    static String times(double factor) {
        return (factor == Math.rint(factor) ? String.valueOf((long) factor) :
                String.format(Locale.ROOT, "%.2f", factor)) + "x";
    }
}

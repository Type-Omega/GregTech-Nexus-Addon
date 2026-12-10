package com.raishxn.gtna.common.data.tooltip;

import com.gregtechceu.gtceu.api.recipe.OverclockingLogic;

import net.minecraft.network.chat.Component;

import com.raishxn.gtna.common.machine.multiblock.electric.MegaAlloyBlastSmelterMachine;
import com.typeomega.lib.tooltip.MultiblockTooltipBuilder;
import com.typeomega.lib.tooltip.TooltipIcon;
import com.typeomega.lib.tooltip.TooltipTheme;

import java.util.List;

import static com.raishxn.gtna.common.data.tooltip.Fmt.change;
import static com.raishxn.gtna.common.data.tooltip.Fmt.num;
import static com.raishxn.gtna.common.data.tooltip.Fmt.times;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.finish;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.own;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.shared;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.start;
import static com.typeomega.lib.tooltip.TooltipArg.coil;
import static com.typeomega.lib.tooltip.TooltipArg.efficiency;
import static com.typeomega.lib.tooltip.TooltipArg.eu;
import static com.typeomega.lib.tooltip.TooltipArg.heat;
import static com.typeomega.lib.tooltip.TooltipArg.parallels;
import static com.typeomega.lib.tooltip.TooltipArg.perfectOverclock;
import static com.typeomega.lib.tooltip.TooltipArg.speed;

/** Coiled multiblocks whose speed and EU depend on the heating coil, with GTCEu's EBF heat rules. */
final class CoilTooltips {

    private CoilTooltips() {}

    static void register() {
        GTNATooltips.register("mega_alloy_blast_smelter", TooltipTheme.THERMAL, CoilTooltips::megaAlloyBlastSmelter);
    }

    private static List<Component> megaAlloyBlastSmelter() {
        String id = "mega_alloy_blast_smelter";
        var b = start("alloy_blast_smelter").line(own(id, "purpose"))
                .line(own(id, "bonus"), efficiency(change(MegaAlloyBlastSmelterMachine.EU_MULTIPLIER)),
                        speed(change(MegaAlloyBlastSmelterMachine.DURATION_MULTIPLIER)))
                .section(TooltipIcon.COIL, shared("sec.coils"));
        ebfHeat(b, MegaAlloyBlastSmelterMachine.HEAT_PER_VOLTAGE_TIER, MegaAlloyBlastSmelterMachine.HEAT_STEP,
                MegaAlloyBlastSmelterMachine.EU_DISCOUNT_PER_STEP);
        b.line(shared("parallel_hatch"), parallels(MegaAlloyBlastSmelterMachine.MAX_PARALLEL_HATCHES));
        return finish(b, id);
    }

    /** GTCEu's EBF heat rules (GTRecipeModifiers.ebfOverclock / OverclockingLogic.heatingCoilOC). */
    static MultiblockTooltipBuilder ebfHeat(MultiblockTooltipBuilder b, int heatPerTier, int step,
                                            double discount) {
        return b.line(shared("coil.heat"), coil(shared("coil.heating_coil")), heat(num(heatPerTier) + " K"))
                .line(shared("coil.discount"), efficiency(change(discount)), heat(num(step) + " K"))
                .line(shared("coil.perfect"), heat(num(2L * step) + " K"),
                        perfectOverclock(times(OverclockingLogic.PERFECT_DURATION_FACTOR_INV)),
                        speed(times(OverclockingLogic.STD_DURATION_FACTOR_INV)),
                        eu(times(OverclockingLogic.STD_VOLTAGE_FACTOR)))
                .warning(shared("coil.too_cold"))
                .warning(shared("voltage_gate"));
    }
}

package com.raishxn.gtna.common.data.tooltip;

import com.gregtechceu.gtceu.api.GTValues;

import net.minecraft.network.chat.Component;

import com.raishxn.gtna.common.data.GTNANaquadahReactors;
import com.raishxn.gtna.common.machine.multiblock.electric.AdvancedFusionReactorMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.ComponentAssemblyLineMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.HyperReactorMachine;
import com.typeomega.lib.tooltip.MultiblockTooltipBuilder;
import com.typeomega.lib.tooltip.TooltipIcon;
import com.typeomega.lib.tooltip.TooltipTheme;

import java.util.List;

import static com.raishxn.gtna.common.data.tooltip.Fmt.num;
import static com.raishxn.gtna.common.data.tooltip.Fmt.seconds;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.finish;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.own;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.shared;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.start;
import static com.raishxn.gtna.common.data.tooltip.HatchTooltips.eut;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.ENRICHED_DURATION;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.FUEL_PER_RUN;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.HYDROGEN_PER_RUN;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.HYPER_TIER;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.LARGE_PLASMA_TIER;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.LARGE_TIER;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.NAQUADAH_DURATION;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.NITROGEN_BOOST;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.OXYGEN_BOOST;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.PLASMA_DURATION_FACTOR;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.PLASMA_FUEL_PER_RUN;
import static com.raishxn.gtna.data.recipe.GTNANaquadahReactorRecipes.PLASMA_PER_RUN;
import static com.typeomega.lib.tooltip.TooltipArg.bonus;
import static com.typeomega.lib.tooltip.TooltipArg.eu;
import static com.typeomega.lib.tooltip.TooltipArg.fluid;
import static com.typeomega.lib.tooltip.TooltipArg.malus;
import static com.typeomega.lib.tooltip.TooltipArg.speed;
import static com.typeomega.lib.tooltip.TooltipArg.tier;
import static com.typeomega.lib.tooltip.TooltipArg.time;
import static com.typeomega.lib.tooltip.TooltipArg.value;

/**
 * Naquadah reactors, Component Assembly Line and Advanced Fusion Reactor (GTOCore ports and a GTNA original): the
 * mechanics are read from GTNA's code and default recipes, the text is GTNA's own.
 */
final class ReactorTooltips {

    private ReactorTooltips() {}

    static void register() {
        GTNATooltips.register("large_naquadah_reactor", TooltipTheme.THERMAL, ReactorTooltips::largeNaquadah);
        GTNATooltips.register("naquadah_hyper_reactor", TooltipTheme.THERMAL, ReactorTooltips::hyperNaquadah);
        GTNATooltips.register("component_assembly_line", TooltipTheme.ELECTRIC, ReactorTooltips::componentAssemblyLine);
        GTNATooltips.register("advanced_fusion_reactor", TooltipTheme.MEGA, ReactorTooltips::advancedFusion);
    }

    private static MultiblockTooltipBuilder runTime(MultiblockTooltipBuilder b, String key) {
        return b.line(shared(key), time(seconds(NAQUADAH_DURATION)), time(seconds(ENRICHED_DURATION)));
    }

    private static MultiblockTooltipBuilder reactorHatches(MultiblockTooltipBuilder b) {
        return b.line(shared("naquadah.hatches"), fluid(GTNANaquadahReactors.MAX_FLUID_INPUTS));
    }

    private static List<Component> largeNaquadah() {
        String id = "large_naquadah_reactor";
        var b = start("generator").line(own(id, "purpose"))
                .section(TooltipIcon.HEAT, shared("sec.power"))
                .line(own(id, "hydrogen"), fluid(FUEL_PER_RUN + " mB"), fluid(HYDROGEN_PER_RUN + " mB"),
                        eu(eut(LARGE_TIER)));
        runTime(b, "naquadah.time")
                .line(own(id, "plasma"), fluid(PLASMA_FUEL_PER_RUN + " mB"), fluid(PLASMA_PER_RUN + " mB"),
                        eu(eut(LARGE_PLASMA_TIER)), speed(PLASMA_DURATION_FACTOR + "x"))
                .line(own(id, "plasma_pair"))
                .line(shared("oc.generator"));
        reactorHatches(b).line(own(id, "rotation"))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }

    private static List<Component> hyperNaquadah() {
        String id = "naquadah_hyper_reactor";
        var b = start("generator").line(own(id, "purpose"), tier(HYPER_TIER))
                .section(TooltipIcon.HEAT, shared("sec.power"))
                .line(own(id, "hydrogen"), fluid(FUEL_PER_RUN + " mB"), fluid(HYDROGEN_PER_RUN + " mB"),
                        eu(eut(HYPER_TIER)), bonus(num(GTValues.V[HYPER_TIER] / GTValues.V[LARGE_TIER]) + "x"));
        runTime(b, "naquadah.time")
                .separator()
                .line(own(id, "boosters"), fluid(PLASMA_PER_RUN + " mB"), bonus(OXYGEN_BOOST + "x"),
                        fluid(PLASMA_PER_RUN + " mB"), bonus(NITROGEN_BOOST + "x"))
                .line(own(id, "best"))
                .line(own(id, "parallel"))
                .line(own(id, "scale"))
                .warning(own(id, "consumed"))
                .line(own(id, "unboosted"))
                .line(own(id, "default"), value(HyperReactorMachine.DEFAULT_BOOST + "x"))
                .separator()
                .line(shared("oc.generator"));
        reactorHatches(b).line(own(id, "ring"));
        return finish(b, id);
    }

    private static List<Component> componentAssemblyLine() {
        String id = "component_assembly_line";
        var b = start("component_assembly").line(own(id, "purpose"))
                .section(TooltipIcon.CASING, shared("sec.operation"))
                .line(own(id, "tier"), tier(ComponentAssemblyLineMachine.MAX_CASING_TIER))
                .line(own(id, "same"))
                .warning(own(id, "gate"));
        HatchTooltips.special(b, id);
        HatchTooltips.standardOc(b);
        b.line(own(id, "energy"), eu(ComponentAssemblyLineMachine.MAX_ENERGY_HATCHES),
                eu(ComponentAssemblyLineMachine.MAX_ENERGY_HATCHES))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }

    private static List<Component> advancedFusion() {
        String id = "advanced_fusion_reactor";
        int max = GTValues.LuV + AdvancedFusionReactorMachine.TIER_EXTENSIONS;
        var b = start("fusion_reactor").line(own(id, "purpose"))
                .section(TooltipIcon.HEAT, shared("sec.power"))
                .line(own(id, "tier"), tier(GTValues.LuV), tier(max))
                .line(own(id, "order"))
                .line(own(id, "buffer"), eu(num(AdvancedFusionReactorMachine.BUFFER_PER_INPUT) + " EU"),
                        tier(GTValues.LuV))
                .line(own(id, "startup"))
                .warning(own(id, "too_big"))
                .warning(own(id, "decay"), malus(num(AdvancedFusionReactorMachine.HEAT_DECAY_PER_TICK) + " EU"))
                .line(own(id, "cross"))
                .separator();
        // EN: Thread and Overclock Hatches only fit the cross-recipe extension, not the main pattern.
        // PT: As escotilhas de Thread e de Overclock só cabem na extensão de receitas cruzadas, não no padrão
        // principal.
        // ZH: 线程仓和超频仓只能装在跨配方扩展里，主结构中没有它们的位置。
        HatchTooltips.special(b, id, "thread_hatch", "overclock_hatch");
        HatchTooltips.standardOc(b);
        b.line(own(id, "energy"), value(AdvancedFusionReactorMachine.MAX_ENERGY_HATCHES),
                value(AdvancedFusionReactorMachine.MAX_ENERGY_HATCHES))
                .warning(own(id, "not_ported"));
        return finish(b, id);
    }
}

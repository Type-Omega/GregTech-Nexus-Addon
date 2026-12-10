package com.raishxn.gtna.common.data.tooltip;

import net.minecraft.network.chat.Component;

import com.raishxn.gtna.common.machine.multiblock.noenergy.HyperPressureReactor;
import com.raishxn.gtna.common.machine.multiblock.noenergy.InfernalCokeOven;
import com.typeomega.lib.tooltip.TooltipIcon;
import com.typeomega.lib.tooltip.TooltipTheme;

import java.util.List;

import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.finish;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.own;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.shared;
import static com.raishxn.gtna.common.data.tooltip.GTNATooltips.start;
import static com.typeomega.lib.tooltip.TooltipArg.bonus;
import static com.typeomega.lib.tooltip.TooltipArg.parallels;
import static com.typeomega.lib.tooltip.TooltipArg.speed;
import static com.typeomega.lib.tooltip.TooltipArg.steam;
import static com.typeomega.lib.tooltip.TooltipArg.time;

/**
 * GTNL steam-age machines outside the parallel-button family: the Infernal Coke Oven and the two Hyper Pressure
 * Reactors. Lines start from GTNL's controller tooltips; numbers come from the machine classes.
 */
final class SteamReactorTooltips {

    private SteamReactorTooltips() {}

    static void register() {
        GTNATooltips.register("infernal_coke_oven", TooltipTheme.THERMAL, SteamReactorTooltips::cokeOven);
        GTNATooltips.register("hyper_pressure_reactor", TooltipTheme.STEAM, () -> reactor("hyper_pressure_reactor"));
        GTNATooltips.register("compact_hyper_pressure_reactor", TooltipTheme.STEAM,
                () -> reactor("compact_hyper_pressure_reactor"));
    }

    private static List<Component> cokeOven() {
        String id = "infernal_coke_oven";
        var b = start("coke_oven").line(own(id, "purpose"))
                .section(TooltipIcon.STEAM, shared("sec.steam"))
                .line(own(id, "speed"), time(InfernalCokeOven.SPEED_STEP_TICKS / 20 + " s"),
                        bonus(Math.round(InfernalCokeOven.SPEED_STEP * 100) + "%"),
                        speed(LargeSteamTooltips.times(InfernalCokeOven.MAX_SPEED)))
                .line(own(id, "parallel"), parallels(InfernalCokeOven.BASE_PARALLEL),
                        parallels(InfernalCokeOven.PARALLEL_INCREASE),
                        time(InfernalCokeOven.TICKS_PER_STAGE / 20 / 60 + " min"),
                        parallels(InfernalCokeOven.MAX_PARALLEL_CAP))
                .line(own(id, "steam"), steam(InfernalCokeOven.BASE_STEAM_PER_TICK + " mB"),
                        steam(InfernalCokeOven.STEAM_INCREASE_PER_STAGE + " mB"))
                .separator()
                .warning(own(id, "cooling"));
        return finish(b, id);
    }

    private static List<Component> reactor(String id) {
        var b = start("high_pressure_reactor").line(own(id, "purpose"));
        b.line(own(id, "parallel"), parallels(HyperPressureReactor.COMPACT_PARALLEL));
        b.separator().line(own("hyper_pressure_reactor", "energy"));
        return finish(b, id);
    }
}

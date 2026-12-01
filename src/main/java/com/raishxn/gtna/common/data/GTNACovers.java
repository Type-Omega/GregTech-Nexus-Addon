package com.raishxn.gtna.common.data;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.cover.CoverDefinition;
import com.gregtechceu.gtceu.client.renderer.cover.IOCoverRenderer;
import com.gregtechceu.gtceu.client.renderer.cover.SimpleCoverRenderer;
import com.gregtechceu.gtceu.common.cover.ConveyorCover;
import com.gregtechceu.gtceu.common.cover.FluidRegulatorCover;
import com.gregtechceu.gtceu.common.cover.PumpCover;
import com.gregtechceu.gtceu.common.cover.RobotArmCover;
import com.gregtechceu.gtceu.common.data.GTCovers;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.cover.DebugEnergyCover;
import com.raishxn.gtna.common.cover.InfiniteElectricSingleblockCover;
import com.raishxn.gtna.common.cover.InfiniteSteamSingleblockCover;

// EN: Hydraulic covers are the Steam-age copies of the LV pump, conveyor, regulator and robot arm, so they take the LV
// tier (rates, GUI). VC_LP_STEAM is a colour, not a tier, and broke them.
// PT: As covers hidráulicas são as cópias da era do vapor da bomba, esteira, regulador e braço LV, por isso usam o tier
// LV (taxas, GUI). VC_LP_STEAM é uma cor, não um tier, e as quebrava.
// ZH: 液压覆盖板是 LV 泵、传送带、调节器和机械臂的蒸汽时代版本，因此使用 LV 等级（速率、界面）。VC_LP_STEAM 是颜色而非等级，曾导致它们失效。
public class GTNACovers {

    public static final CoverDefinition HYDRAULIC_PUMP = GTCovers.register(
            GTNACORE.id("hydraulic_pump"),
            (def, coverable, side) -> new PumpCover(def, coverable, side, GTValues.LV),
            () -> () -> IOCoverRenderer.PUMP_LIKE_COVER_RENDERER);

    public static final CoverDefinition HYDRAULIC_CONVEYOR = GTCovers.register(
            GTNACORE.id("hydraulic_conveyor"),
            (def, coverable, side) -> new ConveyorCover(def, coverable, side, GTValues.LV),
            () -> () -> new IOCoverRenderer(
                    GTCEu.id("block/cover/conveyor"),
                    null,
                    GTCEu.id("block/cover/conveyor_emissive"),
                    GTCEu.id("block/cover/conveyor_inverted_emissive")));

    public static final CoverDefinition HYDRAULIC_REGULATOR = GTCovers.register(
            GTNACORE.id("hydraulic_regulator"),
            (def, coverable, side) -> new FluidRegulatorCover(def, coverable, side, GTValues.LV),
            () -> () -> IOCoverRenderer.PUMP_LIKE_COVER_RENDERER);

    public static final CoverDefinition HYDRAULIC_ARM = GTCovers.register(
            GTNACORE.id("hydraulic_arm"),
            (def, coverable, side) -> new RobotArmCover(def, coverable, side, GTValues.LV),
            () -> () -> new IOCoverRenderer(
                    GTCEu.id("block/cover/arm"),
                    null,
                    GTCEu.id("block/cover/arm_emissive"),
                    GTCEu.id("block/cover/arm_inverted_emissive")));

    public static final CoverDefinition INFINITE_STEAM_SINGLEBLOCK_COVER = GTCovers.register(
            GTNACORE.id("infinite_steam_singleblock_cover"),
            InfiniteSteamSingleblockCover::new,
            () -> () -> IOCoverRenderer.PUMP_LIKE_COVER_RENDERER);

    public static final CoverDefinition INFINITE_ELECTRIC_SINGLEBLOCK_COVER = GTCovers.register(
            GTNACORE.id("infinite_electric_singleblock_cover"),
            InfiniteElectricSingleblockCover::new,
            () -> () -> new IOCoverRenderer(
                    GTCEu.id("block/cover/arm"),
                    null,
                    GTCEu.id("block/cover/arm_emissive"),
                    GTCEu.id("block/cover/arm_inverted_emissive")));

    /** Creative-only test cover: keeps the machine's energy buffer full. */
    public static final CoverDefinition DEBUG_ENERGY_COVER = GTCovers.register(
            GTNACORE.id("debug_energy_cover"),
            DebugEnergyCover::new,
            () -> () -> new SimpleCoverRenderer(GTCEu.id("block/cover/cover_interface_energy")));

    public static void init() {}
}

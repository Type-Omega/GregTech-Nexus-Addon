package com.raishxn.gtna.common.data;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.common.data.machines.GTMachineUtils;
import com.gregtechceu.gtceu.utils.FormattingUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import com.raishxn.gtna.common.machine.electric.WirelessChargerMachine;

import static com.raishxn.gtna.api.registry.GTNARegistry.REGISTRATE;

/** LV and MV Wireless Chargers: power GT single-block machines in the chunks around them. */
public final class GTNAWirelessChargers {

    public static final MachineDefinition[] WIRELESS_CHARGER = GTMachineUtils.registerTieredMachines(
            REGISTRATE, "wireless_charger", WirelessChargerMachine::new,
            (tier, builder) -> {
                int span = WirelessChargerMachine.chunkSpan(tier);
                return builder
                        .langValue("%s Wireless Charger %s".formatted(GTValues.VLVH[tier], GTValues.VLVT[tier]))
                        .rotationState(RotationState.ALL)
                        .overlayTieredHullModel(GTCEu.id("block/machine/part/energy_input_hatch_16a"))
                        .tooltips(
                                Component.translatable("gtna.machine.wireless_charger.tooltip.intro")
                                        .withStyle(ChatFormatting.GRAY),
                                Component.translatable("gtna.machine.wireless_charger.tooltip.range", span, span)
                                        .withStyle(ChatFormatting.AQUA),
                                Component.translatable("gtna.machine.wireless_charger.tooltip.tier",
                                        GTValues.VNF[tier]),
                                Component.translatable("gtna.machine.wireless_charger.tooltip.upkeep",
                                        FormattingUtil.formatNumbers(WirelessChargerMachine.upkeep(tier)))
                                        .withStyle(ChatFormatting.RED),
                                Component.translatable("gtceu.universal.tooltip.voltage_in",
                                        FormattingUtil.formatNumbers(GTValues.V[tier]), GTValues.VNF[tier]),
                                Component.translatable("gtceu.universal.tooltip.energy_storage_capacity",
                                        FormattingUtil.formatNumbers(GTValues.V[tier] * 256L)),
                                Component.translatable("gtna.machine.wireless_charger.tooltip.origin")
                                        .withStyle(ChatFormatting.DARK_GRAY))
                        .register();
            },
            GTValues.LV, GTValues.MV);

    private GTNAWirelessChargers() {}

    public static void init() {}
}

package com.raishxn.gtna.common.item;

import com.gregtechceu.gtceu.api.gui.GuiTextures;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import com.raishxn.gtna.client.renderer.BlockHighlightHandler;
import com.raishxn.gtna.common.data.NexusEnergyNetwork;
import com.raishxn.gtna.config.GTNABalance;
import com.typeomega.lib.data.Int128;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class QuantumTerminalUI {

    private final HeldItemUIFactory.HeldItemHolder holder;
    private final Player player;
    private UUID networkOwner;

    private final List<NexusEnergyNetwork.ConnectionInfo> cachedConnections = new ArrayList<>();

    public QuantumTerminalUI(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        this.holder = holder;
        this.player = player;

        var stack = holder.getHeld();
        var tag = stack.getTag();
        if (tag != null && tag.hasUUID("NetworkID")) {
            this.networkOwner = tag.getUUID("NetworkID");
        } else {
            this.networkOwner = player.getUUID();
        }
    }

    public ModularUI createModularUI() {
        var screen = new DraggableScrollableWidgetGroup(7, 4, 292, 268)
                .setBackground(GuiTextures.DISPLAY);

        screen.addWidget(new ComponentPanelWidget(4, 5, this::addDisplayText)
                .setMaxWidthLimit(282)
                .clickHandler(this::handleLocateClick));

        return new ModularUI(310, 280, holder, player)
                .background(GuiTextures.BACKGROUND)
                .widget(screen);
    }

    /**
     * Handle clicks on connection locate buttons.
     * Only the client-side execution sets the highlight.
     */
    private void handleLocateClick(String componentData, ClickData clickData) {
        if (componentData == null) return;

        // Only process on the client side — set the highlight directly
        if (clickData.isRemote) {
            BlockHighlightHandler.highlightTicks = 100; // ~5 seconds
            String[] parts = componentData.split(", ");
            if (parts.length == 3) {
                try {
                    BlockHighlightHandler.highlightPos = new BlockPos(
                            Integer.parseInt(parts[0]),
                            Integer.parseInt(parts[1]),
                            Integer.parseInt(parts[2]));
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private void addDisplayText(List<Component> textList) {
        if (player.level().isClientSide()) return;

        NexusEnergyNetwork network = NexusEnergyNetwork.get((ServerLevel) player.level());
        network.refreshTelemetry(networkOwner, player.level().getGameTime());
        Int128 energy = network.getEnergy(networkOwner);
        boolean unlimited = network.isUnlimited(networkOwner);
        Int128 maxCapacity = network.getMaxCapacity(networkOwner);
        Int128 inPerTick = network.getLastInputPerTick(networkOwner);
        Int128 rawInPerTick = network.getLastRawInputPerTick(networkOwner);
        Int128 lossPerTick = network.getLastLossPerTick(networkOwner);
        Int128 outPerTick = network.getLastOutputPerTick(networkOwner);

        // Matrix structural stats (from controller)
        boolean matrixFormed = network.isMatrixFormed(networkOwner);
        long totalCapacitors = network.getTotalCapacitors(networkOwner);
        int averageTier = network.getAverageTier(networkOwner);
        double efficiency = network.getEfficiency(networkOwner);
        Int128 transferLimit = network.getTransferLimit(networkOwner);

        // Calculate fill %
        double fillPercentage = 0;
        if (!unlimited && !maxCapacity.isZero()) {
            if (maxCapacity.compareTo(Int128.fromBigInteger(java.math.BigInteger.valueOf(100000L))) < 0) {
                fillPercentage = (double) energy.toLong() / maxCapacity.toLong();
            } else {
                fillPercentage = energy.toBigInteger().doubleValue() / maxCapacity.toBigInteger().doubleValue();
            }
        }

        // Build text bar
        int barLength = 24;
        int filled = (int) Math.round(fillPercentage * barLength);
        StringBuilder bar = new StringBuilder("§b[");
        for (int i = 0; i < barLength; i++) {
            bar.append(i < filled ? "§a█" : "§8▒");
        }
        bar.append("§b]");

        // ═══════════════════════════
        // HEADER
        // ═══════════════════════════
        textList.add(Component.translatable("gtna.nexus.ui.title_terminal"));
        textList.add(Component.literal("§8═══════════════════════════════"));

        // --- Network Info ---
        String ownerName = player.getGameProfile().getName();
        textList.add(Component.translatable("gtna.nexus.ui.network", ownerName));

        // Status
        textList.add(Component.translatable("gtna.nexus.ui.status_online"));

        // Matrix formed
        textList.add(Component
                .translatable(matrixFormed ? "gtna.nexus.ui.matrix_formed" : "gtna.nexus.ui.matrix_not_formed"));

        textList.add(Component.literal("§8───────────────────────────────"));

        // ═══════════════════════════
        // STRUCTURE STATS (from controller)
        // ═══════════════════════════
        textList.add(Component.translatable("gtna.nexus.ui.stats"));
        textList.add(Component.translatable("gtna.nexus.ui.capacitors", totalCapacitors));
        textList.add(NexusNetworkDisplay.capacity(unlimited, maxCapacity));

        String tierName = "N/A";
        if (averageTier > 0 && averageTier < com.gregtechceu.gtceu.api.GTValues.VN.length) {
            tierName = com.gregtechceu.gtceu.api.GTValues.VN[averageTier];
        }
        textList.add(Component.translatable("gtna.nexus.ui.average_tier", tierName, averageTier));
        textList.add(Component.translatable("gtna.nexus.ui.efficiency",
                String.format(java.util.Locale.US, "%.1f", efficiency * 100)));
        textList.add(NexusNetworkDisplay.transfer(unlimited, transferLimit));
        if (unlimited) textList.add(Component.translatable("gtna.nexus.unlimited"));

        boolean crossDim = GTNABalance.isNexusCrossDimensionEnabled(averageTier);
        textList.add(Component.translatable(crossDim ? "gtna.nexus.ui.cross_dim_on" : "gtna.nexus.ui.cross_dim_off"));

        textList.add(Component.literal("§8───────────────────────────────"));

        // ═══════════════════════════
        // ENERGY STATUS
        // ═══════════════════════════
        textList.add(Component.translatable("gtna.nexus.ui.energy"));
        if (!unlimited)
            textList.add(Component.literal(bar.toString() + " §f" + String.format("%.1f%%", fillPercentage * 100.0)));
        textList.add(NexusNetworkDisplay.energy(network, networkOwner));
        textList.add(Component.literal(""));

        // --- IO Stats ---
        textList.add(Component.translatable("gtna.nexus.ui.gross_input", NexusNetworkDisplay.compact(rawInPerTick)));
        textList.add(Component.translatable("gtna.nexus.ui.credited_input", NexusNetworkDisplay.compact(inPerTick)));
        textList.add(Component.translatable("gtna.nexus.ui.loss", NexusNetworkDisplay.compact(lossPerTick)));
        textList.add(Component.translatable("gtna.nexus.ui.output", NexusNetworkDisplay.compact(outPerTick)));
        NexusDirectDebitDisplay.append(textList, network, networkOwner);

        // --- Time to Empty ---
        Component timeToEmpty = calculateTimeToEmpty(network.getExactEnergy(networkOwner), inPerTick, outPerTick);
        textList.add(Component.translatable("gtna.nexus.ui.time_to_empty", timeToEmpty));

        textList.add(Component.literal("§8───────────────────────────────"));

        // ═══════════════════════════
        // CONNECTIONS
        // ═══════════════════════════
        Map<GlobalPos, NexusEnergyNetwork.ConnectionInfo> connections = network.getConnections(networkOwner);
        cachedConnections.clear();
        cachedConnections.addAll(connections.values());

        textList.add(Component.translatable("gtna.nexus.ui.connections", connections.size()));

        for (NexusEnergyNetwork.ConnectionInfo info : cachedConnections) {
            String dirColor = info.isInput ? "§a" : "§c";
            String dirLabel = info.isInput ? "[IN]" : "[OUT]";
            String connTierName = com.gregtechceu.gtceu.api.GTValues.VN[Math.min(info.tier,
                    com.gregtechceu.gtceu.api.GTValues.VN.length - 1)];
            String amount = (info.isInput ? "+" : "-") + NexusNetworkDisplay.compact(info.lastTickEuTransferred);
            String posStr = info.pos.pos().toShortString(); // "x, y, z"
            String dim = info.pos.dimension().location().toString();

            textList.add(
                    Component
                            .literal(dirColor + dirLabel + " §f" + info.amperage + "A " + connTierName + " ")
                            .append(NexusNetworkDisplay.machineName(info.machineType))
                            .append(Component.literal(" §7" + amount + " EU/t"))
                            .withStyle(style -> style
                                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                            Component.translatable("gtna.nexus.ui.connection_hover", posStr, dim)))
                                    .withColor(ChatFormatting.WHITE))
                            .append(ComponentPanelWidget.withButton(Component.literal(" §b[🔍]"), posStr)));
        }

        if (cachedConnections.isEmpty()) {
            textList.add(Component.translatable("gtna.nexus.ui.no_connections"));
        }
    }

    private Component calculateTimeToEmpty(java.math.BigInteger energy, Int128 inPerTick, Int128 outPerTick) {
        if (energy.signum() == 0) return Component.translatable("gtna.nexus.ui.time_empty");
        var drain = outPerTick.toBigInteger().subtract(inPerTick.toBigInteger());
        if (drain.signum() <= 0) return Component.translatable("gtna.nexus.ui.time_charging");
        return Component.literal(
                formatTickDuration(energy.divide(drain).min(java.math.BigInteger.valueOf(Long.MAX_VALUE)).longValue()));
    }

    private String formatTickDuration(long ticks) {
        if (ticks <= 0) return "§c0s";
        long totalSeconds = ticks / 20;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 99999) return "§a> 99999h";
        if (hours > 0) return String.format("§f%dh %02dm %02ds", hours, minutes, seconds);
        if (minutes > 0) return String.format("§f%dm %02ds", minutes, seconds);
        return String.format("§f%ds", seconds);
    }
}

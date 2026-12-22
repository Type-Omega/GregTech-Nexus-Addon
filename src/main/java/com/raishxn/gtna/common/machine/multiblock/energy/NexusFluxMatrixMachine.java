package com.raishxn.gtna.common.machine.multiblock.energy;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.UITemplate;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import com.raishxn.gtna.client.hud.WirelessEnergyHudBridge;
import com.raishxn.gtna.client.renderer.BlockHighlightHandler;
import com.raishxn.gtna.client.renderer.GTNATextures;
import com.raishxn.gtna.common.block.NexusCapacitorBlock;
import com.raishxn.gtna.common.data.FluxMatrices;
import com.raishxn.gtna.common.data.NexusEnergyNetwork;
import com.raishxn.gtna.common.item.NexusNetworkDisplay;
import com.raishxn.gtna.config.ConfigHolder;
import com.raishxn.gtna.config.GTNABalance;
import com.typeomega.lib.data.Int128;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class NexusFluxMatrixMachine extends WorkableMultiblockMachine implements IDisplayUIMachine, IMachineLife {

    private long totalCapacitors = 0;
    private Int128 sumCapacities = Int128.ZERO();
    private int sumTiers = 0;

    private Int128 maxCapacity = Int128.ZERO();
    private int averageTier = 1;
    private int maxTier = 1;
    private Int128 transferLimit = Int128.ZERO();
    /** Efficiency without capacitors, transfer base (EU/t at LV, x4 per tier) and the capacitors for unlimited. */
    public static final double DEFAULT_EFFICIENCY = 0.85;
    public static final long BASE_TRANSFER = 2000L;
    public static final int MAX_CAPACITORS = 750;

    private double efficiency = DEFAULT_EFFICIENCY;
    private boolean unlimited;

    private final List<NexusEnergyNetwork.ConnectionInfo> cachedConnections = new ArrayList<>();

    @com.lowdragmc.lowdraglib.syncdata.annotation.Persisted
    private java.util.UUID ownerUUID = null;

    protected static final com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder MANAGED_FIELD_HOLDER = new com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder(
            NexusFluxMatrixMachine.class,
            WorkableMultiblockMachine.MANAGED_FIELD_HOLDER);

    /** For the plasma column (D-434): network fill 0..1, average tier, flow sign and floors built. */
    @com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
    private float renderFill;
    @com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
    private int renderTier = 1, renderFlow, renderFloors;
    @org.jetbrains.annotations.Nullable
    private com.gregtechceu.gtceu.api.machine.TickableSubscription renderSync;

    public NexusFluxMatrixMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) renderSync = subscribeServerTick(() -> {
            if (getOffsetTimer() % 20 == 0) syncRender();
        });
    }

    @Override
    public void onUnload() {
        if (renderSync != null) {
            renderSync.unsubscribe();
            renderSync = null;
        }
        super.onUnload();
    }

    private void syncRender() {
        if (!isFormed() || !(getLevel() instanceof ServerLevel level) || getOwnerUUID() == null) {
            renderFill = 0;
            return;
        }
        var network = NexusEnergyNetwork.get(level);
        var owner = getOwnerUUID();
        network.refreshTelemetry(owner, level.getGameTime());
        if (network.isUnlimited(owner)) renderFill = 1;
        else {
            var max = network.getMaxCapacity(owner);
            renderFill = max.isZero() ? 0 : (float) Math.min(1, network.getEnergy(owner).toBigInteger().doubleValue() /
                    max.toBigInteger().doubleValue());
        }
        int in = network.getLastInputPerTick(owner).compareTo(network.getLastOutputPerTick(owner));
        renderFlow = Integer.signum(in);
        renderTier = averageTier;
    }

    public float renderFill() {
        return renderFill;
    }

    public int renderTier() {
        return renderTier;
    }

    public int renderFlow() {
        return renderFlow;
    }

    /** Capacitor floors of the formed structure (0 when not formed). */
    public int renderFloors() {
        return renderFloors;
    }

    public java.util.UUID getOwnerUUID() {
        return ownerUUID != null ? ownerUUID : (super.getOwnerUUID() != null ? super.getOwnerUUID() : null);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        recalculateCapacitors();
        var cache = getMultiblockState().getCache();
        if (cache != null && !cache.isEmpty()) {
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (var pos : cache) {
                low = Math.min(low, pos.getY());
                high = Math.max(high, pos.getY());
            }
            // EN: everything but the repeated floors is 13 blocks tall (Tesla Coil, D-437).
            // PT: tudo menos os andares repetidos tem 13 blocos de altura (Bobina de Tesla, D-437).
            // ZH: 除重复层外整体高 13 格（特斯拉线圈，D-437）。
            renderFloors = Math.max(0, high - low + 1 - 13);
        }
        if (getLevel() instanceof ServerLevel serverLevel && getOwnerUUID() != null) {
            // EN: Every matrix of a team adds to the network instead of overwriting it (D-426).
            // PT: Cada matriz do time soma na rede em vez de sobrescrevê-la (D-426).
            // ZH: 队伍的每个矩阵都累加到网络中，而不是覆盖它（D-426）。
            NexusEnergyNetwork.get(serverLevel).putMatrix(getOwnerUUID(), controllerPos(serverLevel),
                    new FluxMatrices.Matrix(totalCapacitors, averageTier, efficiency, maxCapacity, transferLimit,
                            unlimited, serverLevel.dimension().location().toString()));
        }
    }

    private GlobalPos controllerPos(ServerLevel level) {
        return GlobalPos.of(level.dimension(), getPos());
    }

    @Override
    public void onMachineRemoved() {
        if (getLevel() instanceof ServerLevel serverLevel)
            NexusEnergyNetwork.get(serverLevel).removeMatrix(controllerPos(serverLevel));
    }

    @Override
    public void onStructureInvalid() {
        if (getLevel() instanceof ServerLevel serverLevel)
            NexusEnergyNetwork.get(serverLevel).removeMatrix(controllerPos(serverLevel));
        super.onStructureInvalid();
        renderFloors = 0;
        unlimited = false;
        totalCapacitors = 0;
        sumCapacities = Int128.ZERO();
        sumTiers = 0;
        maxCapacity = Int128.ZERO();
        averageTier = 1;
        maxTier = 1;
        transferLimit = Int128.ZERO();
        efficiency = DEFAULT_EFFICIENCY;
    }

    private void recalculateCapacitors() {
        totalCapacitors = 0;
        sumCapacities = Int128.ZERO();
        sumTiers = 0;
        maxTier = 1;

        unlimited = false;
        if (getLevel() != null) {
            for (BlockPos pos : getMultiblockState().getCache()) {
                BlockState blockState = getLevel().getBlockState(pos);
                if (blockState.getBlock() instanceof NexusCapacitorBlock capacitor) {
                    totalCapacitors++;
                    long capacity = GTNABalance.getNexusCapacitorCapacity(capacitor.getTier(),
                            capacitor.getUnitCapacity());
                    sumCapacities.add(new Int128(capacity));
                    sumTiers += capacitor.getTier();
                    maxTier = Math.max(maxTier, capacitor.getTier());
                }
            }
        }
        unlimited = totalCapacitors == MAX_CAPACITORS && sumTiers == MAX_CAPACITORS * GTValues.MAX;

        if (totalCapacitors <= 0) {
            maxCapacity = Int128.ZERO();
            averageTier = 1;
            transferLimit = Int128.ZERO();
            efficiency = DEFAULT_EFFICIENCY;
            return;
        }

        var machineCfg = ConfigHolder.INSTANCE.machines.nexusFluxMatrix;
        var balanceCfg = GTNABalance.getNexusFluxMatrix();

        averageTier = machineCfg.useHighestTierForEfficiency ? maxTier : (int) (sumTiers / totalCapacitors);
        if (averageTier < 1) averageTier = 1;

        maxCapacity = sumCapacities.copy();

        double tierRatio = (averageTier - 1) / 13.0;
        double lossPercent = balanceCfg.efficiency.baseLossPercentAtLV * (1.0 - tierRatio);
        efficiency = 1.0 - (lossPercent / 100.0);
        efficiency = Math.max(balanceCfg.efficiency.minimumEfficiency,
                Math.min(balanceCfg.efficiency.maximumEfficiency, efficiency));
        if ("MATRIX_INPUT_ONCE".equals(GTNABalance.getNexusLossApplication())) {
            efficiency = 1.0 - GTNABalance.getNexusLossBasisPoints(averageTier) / 10_000.0;
        } else if ("NO_LOSS".equals(GTNABalance.getNexusLossApplication())) {
            efficiency = 1.0;
        }

        long fallbackTransfer = BASE_TRANSFER * (long) Math.pow(4, Math.max(0, averageTier - 1));
        transferLimit = Int128.fromString(
                GTNABalance.getNexusTransferLimit(averageTier, Long.toString(fallbackTransfer)),
                new Int128(fallbackTransfer));
        if (unlimited) {
            maxCapacity = Int128.MAX_VALUE.copy();
            transferLimit = Int128.MAX_VALUE.copy();
        }
    }

    public boolean isUnlimited() {
        return unlimited;
    }

    public Int128 getMaxCapacity() {
        return maxCapacity;
    }

    public int getAverageTier() {
        return averageTier;
    }

    public Int128 getTransferLimit() {
        return transferLimit;
    }

    public double getEfficiency() {
        return efficiency;
    }

    @Override
    public ModularUI createUI(Player entityPlayer) {
        var screen = new DraggableScrollableWidgetGroup(7, 4, 292, 175)
                .setBackground(GuiTextures.DISPLAY);

        screen.addWidget(new LabelWidget(4, 5, self().getBlockState().getBlock().getDescriptionId()));
        screen.addWidget(new ComponentPanelWidget(4, 17, this::addDisplayText)
                .setMaxWidthLimit(282)
                .clickHandler(this::handleLocateClick));

        return new ModularUI(310, 270, this, entityPlayer)
                .background(GuiTextures.BACKGROUND)
                .widget(screen)
                .widget(new ButtonWidget(285, 6, 16, 16,
                        new GuiTextureGroup(GuiTextures.BUTTON, GuiTextures.LIGHT_ON), click -> {
                            if (!click.isRemote) return;
                            if (click.button == 1) WirelessEnergyHudBridge.openEditor.run();
                            else WirelessEnergyHudBridge.toggleHud.run();
                        }).setHoverTooltips(Component.translatable("gtna.machine.wireless_energy.hud.toggle"),
                                Component.translatable("gtna.machine.wireless_energy.hud.editor")))
                // The addon logo in the bottom-right corner of the content area (GTNL convention).
                .widget(GTNATextures.logo(281, 161))
                .widget(UITemplate.bindPlayerInventory(entityPlayer.getInventory(), GuiTextures.SLOT, 74, 188, true));
    }

    private void handleLocateClick(String componentData, ClickData clickData) {
        if (componentData == null || !clickData.isRemote) return;

        BlockHighlightHandler.highlightTicks = 100;
        String[] parts = componentData.split(", ");
        if (parts.length != 3) return;

        try {
            BlockHighlightHandler.highlightPos = new BlockPos(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]));
        } catch (NumberFormatException ignored) {}
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        IDisplayUIMachine.super.addDisplayText(textList);
        if (!isFormed()) return;

        textList.add(Component.translatable("gtna.nexus.ui.title_matrix"));
        textList.add(Component.literal("\u00a78--------------------------------"));
        textList.add(Component.translatable("gtna.nexus.ui.capacitors", totalCapacitors));
        textList.add(com.raishxn.gtna.common.item.NexusNetworkDisplay.capacity(unlimited, maxCapacity));

        String tierName = GTValues.VN[Math.min(averageTier, GTValues.VN.length - 1)];
        textList.add(
                Component.translatable("gtna.nexus.ui.average_tier", tierName, averageTier));
        textList.add(
                Component.translatable("gtna.nexus.ui.efficiency", String.format(Locale.US, "%.1f", efficiency * 100)));
        textList.add(com.raishxn.gtna.common.item.NexusNetworkDisplay.transfer(unlimited, transferLimit));
        if (unlimited) textList.add(Component.translatable("gtna.nexus.unlimited"));

        boolean crossDim = GTNABalance.isNexusCrossDimensionEnabled(averageTier);
        textList.add(Component.translatable(crossDim ? "gtna.nexus.ui.cross_dim_on" : "gtna.nexus.ui.cross_dim_off"));

        if (getOwnerUUID() == null || !(getLevel() instanceof ServerLevel serverLevel)) return;

        textList.add(Component.literal("\u00a78--------------------------------"));

        NexusEnergyNetwork network = NexusEnergyNetwork.get(serverLevel);
        network.refreshTelemetry(getOwnerUUID(), serverLevel.getGameTime());
        Int128 energy = network.getEnergy(getOwnerUUID());
        Int128 maxCap = network.getMaxCapacity(getOwnerUUID());
        Int128 inPerTick = network.getLastInputPerTick(getOwnerUUID());
        Int128 rawInPerTick = network.getLastRawInputPerTick(getOwnerUUID());
        Int128 lossPerTick = network.getLastLossPerTick(getOwnerUUID());
        Int128 outPerTick = network.getLastOutputPerTick(getOwnerUUID());

        textList.add(Component.translatable("gtna.nexus.ui.status_online"));

        double fill = 0.0;
        boolean networkUnlimited = network.isUnlimited(getOwnerUUID());
        if (!networkUnlimited && !maxCap.isZero()) {
            try {
                fill = energy.toBigInteger().doubleValue() / maxCap.toBigInteger().doubleValue();
            } catch (Exception ignored) {
                fill = 0.0;
            }
        }

        int barLength = 20;
        int filledCount = (int) Math.round(fill * barLength);
        StringBuilder bar = new StringBuilder("\u00a7b[");
        for (int i = 0; i < barLength; i++) {
            bar.append(i < filledCount ? "\u00a7a|" : "\u00a78|");
        }
        bar.append("\u00a7b]");

        if (!networkUnlimited)
            textList.add(Component.literal(bar + " \u00a7f" + String.format(Locale.US, "%.1f%%", fill * 100.0)));
        textList.add(com.raishxn.gtna.common.item.NexusNetworkDisplay.energy(network, getOwnerUUID()));
        textList.add(Component.translatable("gtna.nexus.ui.gross_input", NexusNetworkDisplay.compact(rawInPerTick)));
        textList.add(Component.translatable("gtna.nexus.ui.credited_input", NexusNetworkDisplay.compact(inPerTick)));
        textList.add(
                Component.translatable("gtna.nexus.ui.loss", NexusNetworkDisplay.compact(lossPerTick)));
        textList.add(Component.translatable("gtna.nexus.ui.output", NexusNetworkDisplay.compact(outPerTick)));
        com.raishxn.gtna.common.item.NexusDirectDebitDisplay.append(textList, network, getOwnerUUID());

        Map<GlobalPos, NexusEnergyNetwork.ConnectionInfo> connections = network.getConnections(getOwnerUUID());
        cachedConnections.clear();
        cachedConnections.addAll(connections.values());

        textList.add(Component.literal("\u00a78--------------------------------"));
        textList.add(Component.translatable("gtna.nexus.ui.connections", connections.size()));
        textList.add(Component.translatable("gtna.nexus.ui.click_to_locate"));

        for (NexusEnergyNetwork.ConnectionInfo info : cachedConnections) {
            String directionColor = info.isInput ? "\u00a7a" : "\u00a7c";
            String directionLabel = info.isInput ? "[IN]" : "[OUT]";
            String connectionTier = GTValues.VN[Math.min(info.tier, GTValues.VN.length - 1)];
            String amount = (info.isInput ? "+" : "-") + NexusNetworkDisplay.compact(info.lastTickEuTransferred);
            String pos = info.pos.pos().toShortString();
            String dimension = info.pos.dimension().location().toString();

            textList.add(Component.literal(directionColor + directionLabel + " \u00a7f" + info.amperage + "A " +
                    connectionTier + " ")
                    .append(com.raishxn.gtna.common.item.NexusNetworkDisplay.machineName(info.machineType))
                    .append(Component.literal("\u00a77 " + amount + " EU/t"))
                    .withStyle(style -> style
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                    Component.translatable("gtna.nexus.ui.connection_hover", pos, dimension)))
                            .withColor(ChatFormatting.WHITE))
                    .append(ComponentPanelWidget.withButton(Component.translatable("gtna.nexus.ui.locate"), pos)));
        }
    }
}

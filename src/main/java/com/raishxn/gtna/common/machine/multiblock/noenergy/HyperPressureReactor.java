package com.raishxn.gtna.common.machine.multiblock.noenergy;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyConfiguratorButton;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockDisplayText;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import com.raishxn.gtna.common.data.GTNAMachines;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nonnull;

/**
 * // EN: Steam-era Hyper Pressure Reactor with Rankine supercritical thermodynamics, Redstone pressure telemetry,
 * // EN: relief-valve venting, and localized overpressure rupture.
 * // PT: Reator de Hiperpressão da era Steam com termodinâmica supercrítica Rankine, telemetria Redstone,
 * // PT: válvula de alívio e ruptura localizada por sobrepressão.
 * // ZH: 蒸汽时代超高压反应堆，具备朗肯超临界热力学、红石压力遥测、泄压阀排气与局部超压破裂机制。
 */
public class HyperPressureReactor extends WorkableMultiblockMachine
                                  implements ITieredMachine, IDisplayUIMachine, IFancyUIMachine {

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            HyperPressureReactor.class, WorkableMultiblockMachine.MANAGED_FIELD_HOLDER);

    /** Recipes the Compact Hyper Pressure Reactor runs at once; the large one runs one. */
    public static final int COMPACT_PARALLEL = 512;

    @Persisted
    @DescSynced
    private double pressureMPa = HyperPressureMath.P_AMBIENT;

    @Persisted
    @DescSynced
    private boolean venting;

    @Persisted
    @DescSynced
    private int ruptureCooldownTicks;

    public HyperPressureReactor(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public int getTier() {
        return 3; // HV
    }

    public double getPressureMPa() {
        return pressureMPa;
    }

    public void setPressureMPa(double pressureMPa) {
        this.pressureMPa = Math.max(HyperPressureMath.P_AMBIENT, pressureMPa);
    }

    public boolean isVenting() {
        return venting;
    }

    public void setVenting(boolean venting) {
        this.venting = venting;
    }

    public int getRuptureCooldownTicks() {
        return ruptureCooldownTicks;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) {
            subscribeServerTick(this::pressureTick);
        }
    }

    private void pressureTick() {
        if (ruptureCooldownTicks > 0) {
            ruptureCooldownTicks--;
            return;
        }
        if (getOffsetTimer() % 20 != 0) return;

        boolean active = isFormed() && recipeLogic.isWorking() && !venting;
        boolean compact = getDefinition() == GTNAMachines.COMPACT_HYPER_PRESSURE_REACTOR;
        int prevSignal = HyperPressureMath.redstoneSignal(pressureMPa);
        HyperPressureMath.StepResult step = HyperPressureMath.stepSecond(pressureMPa, active, compact, venting);
        pressureMPa = step.pressureMPa();

        if (step.ruptured()) {
            ruptureCooldownTicks = HyperPressureMath.RUPTURE_COOLDOWN_TICKS;
            recipeLogic.interruptRecipe();
            if (getLevel() instanceof ServerLevel serverLevel) {
                var pos = getPos();
                serverLevel.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 0.8f, 1.2f);
                serverLevel.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0,
                        pos.getZ() + 0.5, 24, 0.8, 0.6, 0.8, 0.08);
            }
        } else if (step.blowOff() && getLevel() instanceof ServerLevel serverLevel) {
            var pos = getPos();
            serverLevel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.5f);
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.2,
                    pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.03);
        }

        if (prevSignal != HyperPressureMath.redstoneSignal(pressureMPa)) {
            updateSignal();
        }
    }

    @Override
    public int getOutputSignal(@Nullable Direction side) {
        return HyperPressureMath.redstoneSignal(pressureMPa);
    }

    @Override
    public boolean canConnectRedstone(Direction side) {
        return true;
    }

    @Nullable
    public static ModifierFunction recipeModifier(MetaMachine machine, @Nonnull GTRecipe recipe) {
        if (machine instanceof HyperPressureReactor reactor) {
            if (reactor.ruptureCooldownTicks > 0) return ModifierFunction.NULL;
            boolean isCompact = machine.getDefinition() == GTNAMachines.COMPACT_HYPER_PRESSURE_REACTOR;
            int maxParallel = isCompact ? COMPACT_PARALLEL : 1;

            int parallels = ParallelLogic.getParallelAmountWithoutEU(machine, recipe, maxParallel);
            if (parallels == 0) return ModifierFunction.NULL;

            double outputBoost = HyperPressureMath.outputMultiplier(reactor.pressureMPa);
            double durationFactor = HyperPressureMath.durationMultiplier(reactor.pressureMPa);

            return ModifierFunction.builder()
                    .parallels(parallels)
                    .inputModifier(ContentModifier.multiplier(parallels))
                    .outputModifier(ContentModifier.multiplier(parallels * outputBoost))
                    .durationMultiplier(durationFactor)
                    .build();
        }
        return ModifierFunction.NULL;
    }

    @Override
    public ModularUI createUI(Player entityPlayer) {
        return new ModularUI(198, 208, this, entityPlayer)
                .widget(new FancyMachineUIWidget(this, 198, 208));
    }

    @Override
    public void attachConfigurators(com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel configuratorPanel) {
        IFancyUIMachine.super.attachConfigurators(configuratorPanel);
        configuratorPanel.attachConfigurators(new IFancyConfiguratorButton.Toggle(
                GuiTextures.BUTTON_POWER.getSubTexture(0, 0, 1, 0.5),
                GuiTextures.BUTTON_POWER.getSubTexture(0, 0.5, 1, 0.5),
                this::isVenting,
                (clickData, pressed) -> setVenting(pressed))
                .setTooltipsSupplier(pressed -> List.of(
                        Component.literal(pressed ? "Relief Valve: OPEN (Venting -2.5 MPa/s)" :
                                "Relief Valve: CLOSED (Press to vent pressure)"))));
    }

    @Override
    public Widget createUIWidget() {
        var group = new WidgetGroup(0, 0, 182 + 8, 117 + 8);
        var screen = new DraggableScrollableWidgetGroup(4, 4, 182, 117)
                .setBackground(GuiTextures.DISPLAY);

        screen.addWidget(new LabelWidget(4, 5, self().getBlockState().getBlock().getDescriptionId()));

        screen.addWidget(new ComponentPanelWidget(4, 17, this::addDisplayText)
                .setMaxWidthLimit(170));

        group.addWidget(screen);
        group.setBackground(GuiTextures.BACKGROUND_INVERSE);
        return group;
    }

    @Override
    public void addDisplayText(@NotNull List<Component> textList) {
        MultiblockDisplayText.builder(textList, isFormed())
                .setWorkingStatus(recipeLogic.isWorkingEnabled(), recipeLogic.isActive())
                .addWorkingStatusLine()
                .addProgressLine(recipeLogic)
                .addOutputLines(recipeLogic.getLastRecipe());

        if (!isFormed()) return;
        HyperPressureMath.Zone zone = HyperPressureMath.zone(pressureMPa, ruptureCooldownTicks);
        ChatFormatting color = switch (zone) {
            case SWEET_SPOT -> ChatFormatting.GREEN;
            case BLOWOFF -> ChatFormatting.GOLD;
            case RUPTURED -> ChatFormatting.RED;
            case RAMPING -> ChatFormatting.AQUA;
            case AMBIENT -> ChatFormatting.GRAY;
        };
        textList.add(Component.literal(String.format(Locale.ROOT,
                "Pressure: %.1f / %.0f MPa [%s] (RS: %d)",
                pressureMPa, HyperPressureMath.P_SAFE_MAX, zone.name(),
                HyperPressureMath.redstoneSignal(pressureMPa))).withStyle(color));
        textList.add(Component.literal(String.format(Locale.ROOT,
                "Rankine Boost: %.2fx Output | %.2fx Speed",
                HyperPressureMath.outputMultiplier(pressureMPa),
                1.0 / HyperPressureMath.durationMultiplier(pressureMPa))).withStyle(ChatFormatting.YELLOW));
    }
}

package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/** GTNL's large steam mixer, with its optional HV recipe mode. */
public class LargeSteamMixer extends AdjustableSteamParallelMachine {

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            LargeSteamMixer.class, AdjustableSteamParallelMachine.MANAGED_FIELD_HOLDER);

    @Persisted
    @DescSynced
    private boolean hvMode;

    public LargeSteamMixer(IMachineBlockEntity holder, Object... args) {
        super(holder, GTRecipeTypes.MIXER_RECIPES, LargeSteamSpecs.MIXER, true, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    public boolean isHvMode() {
        return hvMode;
    }

    public void setHvMode(boolean hvMode) {
        this.hvMode = hvMode;
    }

    private int hvBonus() {
        return hvMode ? 1 : 0;
    }

    // EN: GTNL LargeSteamMixer.enableHVRecipe: +1 recipe tier and EU factor, 0.25 off the time, 32 parallel in steel.
    // PT: enableHVRecipe do LargeSteamMixer do GTNL: +1 no tier e no fator de EU, -0,25 no tempo, 32 paralelos no aço.
    // ZH: GTNL LargeSteamMixer.enableHVRecipe：配方等级与 EU 系数 +1，时间减 0.25，钢制 32 并行。
    @Override
    public int getRecipeTierLimit() {
        return super.getRecipeTierLimit() + hvBonus();
    }

    @Override
    public double getRecipeEuMultiplier() {
        return getCasingTier() + hvBonus();
    }

    @Override
    public double getRecipeDurationMultiplier() {
        return super.getRecipeDurationMultiplier() - (hvMode ? LargeSteamSpecs.MIXER_HV_DURATION_BONUS : 0);
    }

    @Override
    public int getParallelCap() {
        return hvMode && getCasingTier() >= LargeSteamSpecs.STEEL ? LargeSteamSpecs.MIXER_HV_STEEL_PARALLEL :
                super.getParallelCap();
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(Component.translatable("gtna.multiblock.steam.hv_mode",
                    Component.translatable(hvMode ? "gtna.machine.on" : "gtna.machine.off"))
                    .withStyle(ChatFormatting.YELLOW)
                    .append(ComponentPanelWidget.withButton(Component.literal(" [Toggle]"), "toggleHvMode")));
        }
    }

    @Override
    public void handleDisplayClick(String componentData, ClickData clickData) {
        if (!clickData.isRemote && "toggleHvMode".equals(componentData)) {
            hvMode = !hvMode;
            return;
        }
        super.handleDisplayClick(componentData, clickData);
    }
}

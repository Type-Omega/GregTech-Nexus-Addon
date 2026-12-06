package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;

import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import com.raishxn.gtna.api.machine.multiblock.ParallelMachine;
import com.raishxn.gtna.api.steam.GTNASteamBalance;
import com.raishxn.gtna.common.machine.multiMachineBase.SteamMultiMachineBase;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.Nonnull;

/**
 * A steam multiblock driven by a {@link LargeSteamSpecs.Spec}: recipe tier cap, parallel (bronze start, steel cap),
 * time and EU by casing tier, and GTNL's steam overclock.
 */
public class AdjustableSteamParallelMachine extends SteamMultiMachineBase implements ParallelMachine {

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            AdjustableSteamParallelMachine.class, SteamMultiMachineBase.MANAGED_FIELD_HOLDER);

    private final GTRecipeType recipeType;
    protected final LargeSteamSpecs.Spec spec;
    private final boolean adjustable;

    @Persisted
    private int targetParallel;

    public AdjustableSteamParallelMachine(IMachineBlockEntity holder, GTRecipeType recipeType,
                                          LargeSteamSpecs.Spec spec, boolean adjustable, Object... args) {
        super(holder, false, args);
        this.recipeType = recipeType;
        this.spec = spec;
        this.targetParallel = spec.defaultParallel();
        this.adjustable = adjustable;
    }

    public AdjustableSteamParallelMachine(IMachineBlockEntity holder, GTRecipeType recipeType, int defaultParallel,
                                          int maxParallel, double durationMultiplier, boolean adjustable,
                                          Object... args) {
        this(holder, recipeType, LargeSteamSpecs.fixed(defaultParallel, maxParallel, durationMultiplier), adjustable,
                args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    public LargeSteamSpecs.Spec getSpec() {
        return spec;
    }

    @Override
    public boolean supportsSteamOverclock() {
        return spec.overclock();
    }

    /** Highest voltage tier of recipe this structure accepts (GTNL {@code getTierRecipes()}). */
    public int getRecipeTierLimit() {
        return spec.recipeTier(getCasingTier());
    }

    /** Parallel cap of the [+] button for the casing tier formed now. */
    public int getParallelCap() {
        return spec.parallelCap(getCasingTier());
    }

    /** Recipe time multiplier before the steam overclock. */
    public double getRecipeDurationMultiplier() {
        return spec.durationMultiplier(getCasingTier());
    }

    /** Recipe EU/t multiplier before the steam overclock. */
    public double getRecipeEuMultiplier() {
        return spec.euMultiplier(getCasingTier());
    }

    @Nullable
    @Override
    protected GTRecipe getRealRecipe(@Nonnull GTRecipe recipe) {
        return createThreadedRecipe(recipe);
    }

    @Nullable
    public GTRecipe createThreadedRecipe(@Nonnull GTRecipe recipe) {
        if (recipe.getType() != recipeType) {
            return null;
        }
        return applySpec(recipe);
    }

    // EN: GT5's parallel helper bills the EU/t of every parallel; GTCEu's modifyAllContents leaves EU/t alone, so
    // EN: the parallels go into the EU multiplier.
    // PT: O ParallelHelper do GT5 cobra o EU/t de cada paralelo; o modifyAllContents do GTCEu não mexe no EU/t,
    // PT: então os paralelos entram no multiplicador de EU.
    // ZH: GT5 的并行助手按每个并行计 EU/t；GTCEu 的 modifyAllContents 不改 EU/t，所以并行数计入 EU 倍率。
    /** Tier cap, parallel, time, EU and steam overclock of the spec, applied to a copy of the recipe. */
    @Nullable
    protected GTRecipe applySpec(@Nonnull GTRecipe recipe) {
        // EN: GTNL refuses a recipe above V[getTierRecipes()]; GTCEu's own steam multis stop at LV, GTNA's use the
        // spec.
        // PT: O GTNL recusa receita acima de V[getTierRecipes()]; as multis a vapor do GTCEu param no LV, as do GTNA
        // PT: usam o spec.
        // ZH: GTNL 拒绝高于 V[getTierRecipes()] 的配方；GTCEu 自带蒸汽多方块止于 LV，GTNA 的按 spec。
        if (RecipeHelper.getRecipeEUtTier(recipe) > getRecipeTierLimit()) {
            return null;
        }
        int parallels = ParallelLogic.getParallelAmount(this, recipe, GTNASteamBalance.parallels(getMaxParallel()));
        if (parallels == 0) {
            return null;
        }
        int oc = getSteamOverclock();
        GTRecipe modified = ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallels))
                .durationMultiplier(
                        GTNASteamBalance.duration(getRecipeDurationMultiplier()) * overclockDuration(oc))
                .eutMultiplier(parallels * getRecipeEuMultiplier() * overclockEu(oc))
                .parallels(parallels)
                .build()
                .apply(recipe.copy());
        // Machines not driven by GTNL numbers keep GTNA's 2x high-pressure speed.
        return spec.tierScaled() ? modified : applyHighPressure(modified);
    }

    @Override
    public int getMaxParallel() {
        return Math.max(1, Math.min(targetParallel, getParallelCap()));
    }

    public void setTargetParallel(int parallel) {
        this.targetParallel = Math.max(1, Math.min(Math.max(spec.maxParallel(), getParallelCap()), parallel));
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (adjustable && isFormed()) {
            textList.add(Component.translatable("gtna.multiblock.parallel_amount", getMaxParallel())
                    .withStyle(ChatFormatting.GOLD));
            textList.add(Component.translatable("gtna.multiblock.steam.parallel_buttons")
                    .append(ComponentPanelWidget.withButton(Component.literal("[-] "), "parallelSub"))
                    .append(ComponentPanelWidget.withButton(Component.literal("[+]"), "parallelAdd")));
        }
    }

    // EN: GTNL machines gain from the casing tier (time, EU, recipe tier, parallel), not GTNA's flat 2x speed.
    // PT: Máquinas GTNL ganham com o tier da carcaça (tempo, EU, tier de receita, paralelo), não com o 2x fixo do GTNA.
    // ZH: GTNL 机器的收益来自外壳等级（时间、EU、配方等级、并行），而非 GTNA 固定的 2 倍速度。
    @Override
    protected void addHighPressureText(List<Component> textList) {
        if (spec.tierScaled()) {
            addSteelCasingText(textList, getRecipeTierLimit(), getParallelCap());
        } else {
            super.addHighPressureText(textList);
        }
    }

    @Override
    public void handleDisplayClick(String componentData, ClickData clickData) {
        super.handleDisplayClick(componentData, clickData);
        if (!adjustable || clickData.isRemote) {
            return;
        }
        if ("parallelSub".equals(componentData)) {
            stepParallel(false);
        } else if ("parallelAdd".equals(componentData)) {
            stepParallel(true);
        }
    }

    /** The [+] (doubles, up to the cap of the casing tier) and [-] (halves) buttons. */
    public void stepParallel(boolean up) {
        this.targetParallel = up ? Math.min(getParallelCap(), Math.max(1, getMaxParallel() * 2)) :
                Math.max(1, getMaxParallel() / 2);
    }
}

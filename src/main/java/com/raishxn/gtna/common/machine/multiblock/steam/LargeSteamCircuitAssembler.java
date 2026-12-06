package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.machine.multiblock.part.ItemBusPartMachine;

import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.raishxn.gtna.api.steam.GTNASteamBalance;
import com.raishxn.gtna.common.machine.multiMachineBase.SteamMultiMachineBase;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.Nonnull;

public class LargeSteamCircuitAssembler extends SteamMultiMachineBase {

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            LargeSteamCircuitAssembler.class, SteamMultiMachineBase.MANAGED_FIELD_HOLDER);

    public static final int MAX_PARALLELS = LargeSteamSpecs.CIRCUIT_ASSEMBLER.bronzeParallel();
    public static final int ENGRAVING_NEEDED = 16;
    public static final int OUTPUT_MULTIPLIER = 2;
    public static final int DURATION_MULTIPLIER = 4;

    @Persisted
    private boolean multiplyMode = true;

    @Persisted
    private Item engravedCircuit;

    @Persisted
    private int engravedCount;

    public LargeSteamCircuitAssembler(IMachineBlockEntity holder, Object... args) {
        super(holder, false, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Nullable
    @Override
    protected GTRecipe getRealRecipe(@Nonnull GTRecipe recipe) {
        if (recipe.getType() != GTRecipeTypes.CIRCUIT_ASSEMBLER_RECIPES || engravedCircuit == null ||
                engravedCount < ENGRAVING_NEEDED) {
            return null;
        }
        List<Content> itemOutputs = recipe.outputs.get(ItemRecipeCapability.CAP);
        if (itemOutputs == null || itemOutputs.isEmpty()) {
            return null;
        }

        ItemStack[] outputStacks = ItemRecipeCapability.CAP.of(itemOutputs.get(0).content).getItems();
        if (outputStacks.length == 0) {
            return null;
        }
        ItemStack output = outputStacks[0];
        if (output.getItem() != engravedCircuit) {
            return null;
        }

        var spec = LargeSteamSpecs.CIRCUIT_ASSEMBLER;
        int casingTier = getCasingTier();
        if (RecipeHelper.getRecipeEUtTier(recipe) > spec.recipeTier(casingTier)) {
            return null;
        }
        int parallels = ParallelLogic.getParallelAmount(this, recipe,
                GTNASteamBalance.parallels(spec.parallelCap(casingTier)));
        if (parallels == 0) {
            return null;
        }

        GTRecipe modified = recipe.copy();
        if (multiplyMode) {
            modified.outputs.put(ItemRecipeCapability.CAP, List.of(
                    itemOutputs.get(0).copy(ItemRecipeCapability.CAP, ContentModifier.multiplier(OUTPUT_MULTIPLIER))));
        }

        modified = ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallels))
                .parallels(parallels)
                .durationMultiplier(GTNASteamBalance.duration(
                        (multiplyMode ? DURATION_MULTIPLIER : 1) * spec.durationMultiplier(casingTier)) *
                        overclockDuration(getSteamOverclock()))
                .eutMultiplier(parallels * spec.euMultiplier(casingTier) * overclockEu(getSteamOverclock()))
                .build()
                .apply(modified);
        return modified;
    }

    @Override
    protected void addHighPressureText(List<Component> textList) {
        int casingTier = getCasingTier();
        addSteelCasingText(textList, LargeSteamSpecs.CIRCUIT_ASSEMBLER.recipeTier(casingTier),
                LargeSteamSpecs.CIRCUIT_ASSEMBLER.parallelCap(casingTier));
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(ComponentPanelWidget.withButton(
                    Component.translatable("gtna.machine.large_steam_circuit_assembler.engrave_circuit"),
                    "engraveCircuit"));
            textList.add(Component.translatable("gtna.machine.large_steam_circuit_assembler.circuit",
                    engravedCircuit == null ? Component.literal("none") :
                            Component.translatable(engravedCircuit.getDescriptionId())));
            if (engravedCircuit != null && engravedCount < ENGRAVING_NEEDED) {
                textList.add(Component.translatable("gtna.machine.large_steam_circuit_assembler.remaining",
                        ENGRAVING_NEEDED - engravedCount).withStyle(ChatFormatting.YELLOW));
            }
            textList.add(Component.translatable("gtna.machine.large_steam_circuit_assembler.multiply_mode",
                    multiplyMode ? Component.translatable("gtna.machine.on") :
                            Component.translatable("gtna.machine.off"))
                    .append(ComponentPanelWidget.withButton(Component.literal(" [Toggle]"), "toggleMultiplyMode")));
        }
    }

    @Override
    public boolean supportsSteamOverclock() {
        return true;
    }

    @Override
    public void handleDisplayClick(String componentData, ClickData clickData) {
        super.handleDisplayClick(componentData, clickData);
        if (clickData.isRemote) {
            return;
        }
        if ("toggleMultiplyMode".equals(componentData)) {
            multiplyMode = !multiplyMode;
            return;
        }
        if (!"engraveCircuit".equals(componentData)) {
            return;
        }
        for (IMultiPart part : getParts()) {
            if (!(part instanceof ItemBusPartMachine bus)) {
                continue;
            }
            NotifiableItemStackHandler inventory = bus.getInventory();
            IO io = inventory.getHandlerIO();
            if (io != IO.IN && io != IO.BOTH) {
                continue;
            }
            for (int i = 0; i < inventory.getSlots(); i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (stack.isEmpty() || !isCircuit(stack)) {
                    continue;
                }
                int taken;
                if (stack.getItem() == engravedCircuit) {
                    taken = Math.min(ENGRAVING_NEEDED - engravedCount, stack.getCount());
                    engravedCount += taken;
                } else {
                    taken = Math.min(ENGRAVING_NEEDED, stack.getCount());
                    engravedCircuit = stack.getItem();
                    engravedCount = taken;
                }
                inventory.extractItemInternal(i, taken, false);
                if (engravedCount >= ENGRAVING_NEEDED) {
                    return;
                }
            }
        }
    }

    private static boolean isCircuit(ItemStack stack) {
        for (TagKey<Item> tagKey : stack.getTags().toList()) {
            if (tagKey.location().toString().contains("gtceu:circuits/")) {
                return true;
            }
        }
        return false;
    }
}

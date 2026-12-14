package com.raishxn.gtna.common.machine.trait;

import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import com.raishxn.gtna.utils.GTNARecipeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Per-thread lines for the controller display. */
final class ThreadDisplay {

    private ThreadDisplay() {}

    static List<Component> lines(List<GTNARecipeUtils.ActiveRecipe> activeRecipes,
                                 java.util.Map<GTNARecipeUtils.ActiveRecipe, Component> waitReasons) {
        List<Component> infoList = new ArrayList<>();
        for (int i = 0; i < activeRecipes.size(); i++) {
            GTNARecipeUtils.ActiveRecipe active = activeRecipes.get(i);
            int prog = active.progress;
            int max = active.maxProgress;
            float currentSec = prog / 20.0f;
            float maxSec = max / 20.0f;
            int percentage = max > 0 ? (int) ((prog / (float) max) * 100) : 0;
            ChatFormatting percentColor = percentage < 33 ? ChatFormatting.RED :
                    (percentage < 66 ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
            MutableComponent line1 = Component.translatable("gtna.multiblock.thread_line",
                    i + 1,
                    Component.literal(String.format(Locale.US, "%.1fs / %.1fs ", currentSec, maxSec))
                            .withStyle(ChatFormatting.WHITE),
                    Component.literal(String.format("(%d%%)", percentage)).withStyle(percentColor))
                    .withStyle(ChatFormatting.GOLD);
            infoList.add(line1);
            Component waiting = waitReasons.get(active);
            if (waiting != null) {
                infoList.add(Component.translatable("gtna.multiblock.thread_waiting", waiting)
                        .withStyle(ChatFormatting.RED));
            }
            Component outputComponent = Component.translatable("gtna.multiblock.unknown");
            int totalCount = 1;
            if (active.recipe.outputs.containsKey(ItemRecipeCapability.CAP)) {
                List<Content> itemOutputs = active.recipe.outputs.get(ItemRecipeCapability.CAP);
                if (itemOutputs != null && !itemOutputs.isEmpty()) {
                    Content content = itemOutputs.get(0);
                    Object inner = content.getContent();
                    if (inner instanceof ItemStack stack) {
                        outputComponent = stack.getHoverName();
                        totalCount = stack.getCount();
                    } else if (inner instanceof SizedIngredient sized) {
                        ItemStack[] stacks = sized.getItems();
                        if (stacks.length > 0) outputComponent = stacks[0].getHoverName();
                        totalCount = sized.getAmount();
                    } else if (inner instanceof Ingredient ing) {
                        ItemStack[] stacks = ing.getItems();
                        if (stacks.length > 0) outputComponent = stacks[0].getHoverName();
                    }
                }
            }
            double timePerItem = (maxSec > 0 && totalCount > 0) ? (maxSec / totalCount) : maxSec;
            String outputName = outputComponent.getString();
            String displayName = outputName;
            int maxLength = 20;
            if (displayName.length() > maxLength) {
                displayName = displayName.substring(0, maxLength) + "...";
            }
            MutableComponent line2 = Component.translatable("gtna.multiblock.output_line",
                    Component.literal(displayName)
                            .withStyle(Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE).withHoverEvent(
                                    new HoverEvent(HoverEvent.Action.SHOW_TEXT, outputComponent))),
                    totalCount,
                    Component.literal(String.format(Locale.US, " (%.2fs/item)", timePerItem))
                            .withStyle(ChatFormatting.GRAY))
                    .withStyle(ChatFormatting.DARK_GRAY);

            infoList.add(line2);
        }
        return infoList;
    }
}

package com.raishxn.gtna.integration.pipez;

import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.data.recipe.VanillaRecipeHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNAMaterials;
import com.raishxn.gtna.config.ConfigHolder;

import java.util.function.Consumer;

/**
 * Pipez balance and recipes from GregTech Odyssey (GTOCore, LGPLv3, permission of the GTO team): GT recipes for the
 * pipes and upgrades, no energy pipe, item pipes on a fixed 20-tick cycle and fluid pipes moving once per second
 * ({@code mixin/pipez}). GTO materials GTNA does not have are replaced by GTCEu/GTNA materials of the same tier.
 */
public final class PipezIntegration {

    private static final String MOD = "pipez";
    private static final String[] REPLACED = { "item_pipe", "fluid_pipe", "universal_pipe", "energy_pipe",
            "basic_upgrade", "improved_upgrade", "advanced_upgrade", "ultimate_upgrade", "filter_destination_tool",
            "wrench" };

    private PipezIntegration() {}

    public static boolean active() {
        return ModList.get() != null && ModList.get().isLoaded(MOD) && ConfigHolder.INSTANCE != null &&
                ConfigHolder.INSTANCE.gameplay.pipezGtoBalance;
    }

    private static Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(MOD, path));
    }

    public static void removeRecipes(Consumer<ResourceLocation> consumer) {
        if (!active()) return;
        for (String id : REPLACED) consumer.accept(new ResourceLocation(MOD, id));
    }

    public static void addRecipes(Consumer<FinishedRecipe> provider) {
        if (!active()) return;
        VanillaRecipeHelper.addShapedRecipe(provider, GTNACORE.id("pipez/item_pipe"),
                new ItemStack(item("item_pipe"), 12),
                "AAA", "BBB", "AAA",
                'A', new MaterialEntry(TagPrefix.ingot, GTMaterials.Iron),
                'B', new MaterialEntry(TagPrefix.pipeSmallItem, GTMaterials.Cobalt));
        VanillaRecipeHelper.addShapedRecipe(provider, GTNACORE.id("pipez/fluid_pipe"),
                new ItemStack(item("fluid_pipe"), 12),
                "AAA", "BBB", "AAA",
                'A', new MaterialEntry(TagPrefix.ingot, GTMaterials.Bronze),
                'B', new MaterialEntry(TagPrefix.pipeSmallFluid, GTMaterials.Potin));
        // EN: GTO uses a huge restrictive Cupronickel pipe and a Redstone Alloy frame; GTCEu has neither here.
        // PT: O GTO usa cano restritivo enorme de Cupronickel e estrutura de Redstone Alloy; não existem aqui.
        // ZH: GTO 使用巨型白铜限制管道和红石合金框架；此处均不存在。
        VanillaRecipeHelper.addShapedRecipe(provider, GTNACORE.id("pipez/universal_pipe"),
                new ItemStack(item("universal_pipe"), 12),
                "AAA", "BCD", "EEE",
                'A', item("fluid_pipe"),
                'B', new MaterialEntry(TagPrefix.pipeHugeItem, GTMaterials.Cobalt),
                'C', new MaterialEntry(TagPrefix.frameGt, GTMaterials.Steel),
                'D', new MaterialEntry(TagPrefix.pipeNonupleFluid, GTMaterials.TinAlloy),
                'E', item("item_pipe"));
        upgrade(provider, "basic_upgrade", new MaterialEntry(TagPrefix.ingot, GTMaterials.WroughtIron),
                new MaterialEntry(TagPrefix.ingot, GTMaterials.RedAlloy), Items.PISTON, Items.REDSTONE_TORCH);
        upgrade(provider, "improved_upgrade", new MaterialEntry(TagPrefix.ingot, GTMaterials.Steel),
                new MaterialEntry(TagPrefix.ingot, GTMaterials.Electrum), GTItems.ELECTRIC_PISTON_LV.asItem(),
                item("basic_upgrade"));
        upgrade(provider, "advanced_upgrade", new MaterialEntry(TagPrefix.ingot, GTNAMaterials.DarkSteel),
                new MaterialEntry(TagPrefix.ingot, GTMaterials.BlackSteel), GTItems.ELECTRIC_PISTON_MV.asItem(),
                item("improved_upgrade"));
        upgrade(provider, "ultimate_upgrade", new MaterialEntry(TagPrefix.ingot, GTMaterials.VanadiumSteel),
                new MaterialEntry(TagPrefix.ingot, GTMaterials.BlueSteel), GTItems.ELECTRIC_PISTON_HV.asItem(),
                item("advanced_upgrade"));
        VanillaRecipeHelper.addShapedRecipe(provider, GTNACORE.id("pipez/filter_destination_tool"),
                new ItemStack(item("filter_destination_tool")),
                "A A", "BCB", "BDB",
                'A', new MaterialEntry(TagPrefix.wireGtSingle, GTMaterials.RedAlloy),
                'B', new MaterialEntry(TagPrefix.plate, GTMaterials.WroughtIron),
                'C', Items.REDSTONE_TORCH, 'D', GTItems.VACUUM_TUBE.asItem());
        VanillaRecipeHelper.addShapedRecipe(provider, GTNACORE.id("pipez/wrench"), new ItemStack(item("wrench")),
                " A ", " BA", "B  ",
                'A', new MaterialEntry(TagPrefix.gem, GTMaterials.Flint),
                'B', new MaterialEntry(TagPrefix.rod, GTMaterials.Wood));
    }

    private static void upgrade(Consumer<FinishedRecipe> provider, String name, MaterialEntry top, MaterialEntry side,
                                Object core, Object bottom) {
        VanillaRecipeHelper.addShapedRecipe(provider, GTNACORE.id("pipez/" + name), new ItemStack(item(name)),
                "AAA", "BCB", "BDB", 'A', top, 'B', side, 'C', core, 'D', bottom);
    }

    /** The permission asks to name the origin in game, as GTO does for GTNH. */
    public static void onTooltip(ItemTooltipEvent event) {
        if (!active()) return;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (id == null || !MOD.equals(id.getNamespace())) return;
        if (!id.getPath().endsWith("_pipe")) return;
        event.getToolTip().add(Component.translatable("gtna.tooltip.pipez.gto_balance")
                .withStyle(ChatFormatting.DARK_AQUA));
        event.getToolTip().add(Component.translatable("gtna.tooltip.pipez.gto_origin")
                .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
    }
}

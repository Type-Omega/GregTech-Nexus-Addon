package com.raishxn.gtna.common.data;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.block.EyeOfHarmonyBlockItem;
import com.raishxn.gtna.common.block.MEStorageCoreBlock;
import com.raishxn.gtna.common.data.tooltip.GTNATooltips;
import com.raishxn.gtna.common.item.RealityRipperSwordItem;
import com.raishxn.gtna.common.item.armor.QuantumCosmicNexusArmorItem;
import com.raishxn.gtna.integration.ae2.wireless.WirelessNetworkBindingToolItem;
import com.typeomega.lib.tooltip.TooltipBorders;
import com.typeomega.lib.tooltip.TooltipTheme;

/**
 * Tooltip of every GTNA multiblock: the GTNH-style layout of the lib built by {@link GTNATooltips} (D-410,
 * D-432). Runs after every other tooltip pass and replaces the builder, so the multiblock shows only this layout. A
 * multiblock without a lib tooltip gets none, and {@code everyMultiblockUsesTheStandardTooltip} fails.
 */
public final class GTNAMultiblockTooltips {

    private GTNAMultiblockTooltips() {}

    public static void applyAll() {
        for (MachineDefinition definition : GTRegistries.MACHINES) {
            if (!GTNACORE.MOD_ID.equals(definition.getId().getNamespace())) {
                continue;
            }
            String path = definition.getId().getPath();
            if (definition instanceof MultiblockMachineDefinition) {
                if (GTNATooltips.has(path)) {
                    definition.setTooltipBuilder((stack, components) -> components.addAll(GTNATooltips.build(path)));
                }
                continue;
            }
            if (TooltipBorders.of(definition.getId()) != null) {
                continue;
            }
            if (path.equals("wireless_energy_network_input_terminal") ||
                    path.equals("wireless_energy_network_output_terminal")) {
                TooltipBorders.register(definition.getId(), TooltipTheme.NEXUS_NETWORK);
            } else if (path.contains("steam") && path.contains("steel")) {
                TooltipBorders.register(definition.getId(), TooltipTheme.STEEL);
            } else if (path.contains("steam") && definition.getTier() <= GTValues.LV) {
                TooltipBorders.register(definition.getId(), TooltipTheme.STEAM);
            } else {
                TooltipBorders.register(definition.getId(), TooltipTheme.forTier(definition.getTier()));
            }
        }
        TooltipBorders.registerResolver(GTNAMultiblockTooltips::itemBorder);
    }

    private static TooltipTheme itemBorder(ItemStack stack) {
        var item = stack.getItem();
        if (item instanceof WirelessNetworkBindingToolItem) return TooltipTheme.NEXUS_NETWORK;
        if (item instanceof RealityRipperSwordItem || item instanceof QuantumCosmicNexusArmorItem ||
                item instanceof EyeOfHarmonyBlockItem) {
            return TooltipTheme.MEGA;
        }
        if (item instanceof BlockItem bi && bi.getBlock() instanceof MEStorageCoreBlock) {
            return TooltipTheme.ELECTRIC;
        }
        var id = ForgeRegistries.ITEMS.getKey(item);
        if (id != null && GTNACORE.MOD_ID.equals(id.getNamespace())) {
            String path = id.getPath();
            if (path.contains("nexus_terminal") || path.contains("nexus_structure_terminal")) {
                return TooltipTheme.NEXUS_NETWORK;
            }
            if (path.contains("coordinate_card") || path.contains("tesseract_target_marker") ||
                    path.contains("deposit_data")) {
                return TooltipTheme.ELECTRIC;
            }
        }
        return null;
    }

    /** Whether a GTNA multiblock registry path has a tooltip from this class. */
    public static boolean has(String path) {
        return GTNATooltips.has(path);
    }
}

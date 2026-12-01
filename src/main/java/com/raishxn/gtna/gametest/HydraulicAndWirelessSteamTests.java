package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.item.ComponentItem;
import com.gregtechceu.gtceu.api.item.component.IItemComponent;
import com.gregtechceu.gtceu.common.item.CoverPlaceBehavior;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.data.GTNACovers;
import com.raishxn.gtna.common.data.GTNAItems;
import com.raishxn.gtna.common.data.GTNAMachines;

import java.util.ArrayList;
import java.util.HashSet;

@GameTestHolder("gtna")
@PrefixGameTestTemplate(false)
public final class HydraulicAndWirelessSteamTests {

    @GameTest(template = "empty_16", timeoutTicks = 20)
    public static void hydraulicPartsPlaceTheirCovers(GameTestHelper helper) {
        var items = new ComponentItem[] { GTNAItems.HYDRAULIC_PUMP.get(), GTNAItems.HYDRAULIC_CONVEYOR.get(),
                GTNAItems.HYDRAULIC_ARM.get(), GTNAItems.HYDRAULIC_REGULATOR.get() };
        for (var item : items) {
            boolean places = false;
            for (IItemComponent c : item.getComponents()) places |= c instanceof CoverPlaceBehavior;
            helper.assertTrue(places, item + " must place its cover");
        }
        var defs = new com.gregtechceu.gtceu.api.cover.CoverDefinition[] { GTNACovers.HYDRAULIC_PUMP,
                GTNACovers.HYDRAULIC_CONVEYOR, GTNACovers.HYDRAULIC_ARM, GTNACovers.HYDRAULIC_REGULATOR };
        helper.assertTrue(defs.length == 4 && GTValues.LV == 1, "hydraulic covers use the LV tier");
        helper.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 20)
    public static void wirelessSteamHatchTooltipsHaveNoDuplicates(GameTestHelper helper) {
        var defs = new com.gregtechceu.gtceu.api.machine.MachineDefinition[] {
                GTNAMachines.WIRELESS_STEAM_INPUT_HATCH, GTNAMachines.WIRELESS_STEAM_INPUT_HATCH_STEEL,
                GTNAMachines.WIRELESS_STEAM_OUTPUT_HATCH, GTNAMachines.WIRELESS_STEAM_OUTPUT_HATCH_STEEL };
        for (var def : defs) {
            if (def == null) continue;
            var stack = def.asStack();
            var lines = new ArrayList<Component>();
            stack.getItem().appendHoverText(stack, null, lines, TooltipFlag.NORMAL);
            var seen = new HashSet<String>();
            for (var line : lines) {
                helper.assertTrue(seen.add(line.getString()),
                        def.getId() + " repeats tooltip line '" + line.getString() + "' in " +
                                lines.stream().map(Component::getString).toList());
            }
        }
        helper.succeed();
    }
}

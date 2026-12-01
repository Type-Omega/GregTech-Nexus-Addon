package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TieredEnergyMachine;
import com.gregtechceu.gtceu.common.data.GTMachines;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.data.GTNAWirelessChargers;
import com.raishxn.gtna.common.machine.electric.WirelessChargerMachine;

@GameTestHolder("gtna")
@PrefixGameTestTemplate(false)
public final class WirelessChargerTests {

    private static TieredEnergyMachine place(GameTestHelper helper, BlockPos pos,
                                             com.gregtechceu.gtceu.api.machine.MachineDefinition def) {
        helper.setBlock(pos, def.getBlock());
        return (TieredEnergyMachine) ((MetaMachineBlockEntity) helper.getBlockEntity(pos)).getMetaMachine();
    }

    private static WirelessChargerMachine charger(GameTestHelper helper) {
        var charger = (WirelessChargerMachine) place(helper, new BlockPos(1, 1, 1),
                GTNAWirelessChargers.WIRELESS_CHARGER[GTValues.LV]);
        charger.energyContainer.changeEnergy(charger.energyContainer.getEnergyCapacity());
        return charger;
    }

    @GameTest(template = "empty_16", timeoutTicks = 200)
    public static void chargerPowersMachinesOfItsTier(GameTestHelper helper) {
        var charger = charger(helper);
        var furnace = place(helper, new BlockPos(3, 1, 1), GTMachines.ELECTRIC_FURNACE[GTValues.LV]);
        charger.scan(helper.getLevel());
        helper.assertTrue(charger.targetCount() >= 1, "the LV furnace next to the charger must be a target");
        helper.succeedWhen(() -> helper.assertTrue(furnace.energyContainer.getEnergyStored() > 0,
                "the LV furnace must receive energy without cables"));
    }

    @GameTest(template = "empty_16", timeoutTicks = 60)
    public static void chargerSkipsHigherTierMachines(GameTestHelper helper) {
        var charger = charger(helper);
        var furnace = place(helper, new BlockPos(3, 1, 1), GTMachines.ELECTRIC_FURNACE[GTValues.HV]);
        charger.scan(helper.getLevel());
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(furnace.energyContainer.getEnergyStored() == 0,
                    "an LV charger must not power an HV machine");
            helper.succeed();
        });
    }
}

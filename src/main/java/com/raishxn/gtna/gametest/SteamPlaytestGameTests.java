package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.data.GTNAMachines;
import com.raishxn.gtna.common.machine.multiblock.steam.SteamItemVaultMachine;
import com.raishxn.gtna.common.machine.multiblock.steam.SteamVaultPanelWidget;
import io.netty.buffer.Unpooled;

@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class SteamPlaytestGameTests {

    private SteamPlaytestGameTests() {}

    @GameTest(template = "empty_12", timeoutTicks = 20)
    public static void arcLanceAssemblerOutputIsUnbreakable(GameTestHelper helper) {
        var recipe = (GTRecipe) helper.getLevel().getRecipeManager()
                .byKey(GTCEu.id("assembler/vajra_assembly")).orElseThrow();
        var output = ItemRecipeCapability.CAP.of(recipe.getOutputContents(ItemRecipeCapability.CAP).get(0)
                .getContent()).getItems()[0].copy();
        helper.assertTrue(output.getOrCreateTag().getBoolean(ToolHelper.UNBREAKABLE_KEY),
                "Assembler output must carry the Arc Lance's unbreakable flag");
        ToolHelper.damageItem(output, null, 1);
        helper.assertTrue(output.getDamageValue() == 0, "GT tool use must leave the Arc Lance undamaged");
        helper.succeed();
    }

    @GameTest(template = "empty_12", timeoutTicks = 20)
    public static void steamVaultLabelsUseServerCounts(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, GTNAMachines.STEAM_ITEM_VAULT.getBlock());
        var vault = (SteamItemVaultMachine) MetaMachine.getMachine(helper.getLevel(), helper.absolutePos(pos));
        var storage = vault.getVaultHandler();
        storage.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 128));
        storage.setStackInSlot(1, new ItemStack(Items.COPPER_INGOT, 3));

        var panel = new SteamVaultPanelWidget(vault, 0, 0);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            panel.writeInitialData(buffer);
            helper.assertTrue(panel.getDistinctCount() == 2, "Server-side slot label must see the occupied slots");
            helper.assertTrue(panel.getTotalCount() == 131, "Server-side item label must include large stacks");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }
}

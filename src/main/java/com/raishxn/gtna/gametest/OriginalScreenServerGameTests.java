package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The screens of GTNA's original multiblocks mount on the dedicated server: the server builds the same screen as the
 * client to sync it, and a painter lambda made there used to load GuiGraphics (a client class) and drop the player.
 */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class OriginalScreenServerGameTests {

    private static final String[] ORIGINALS = { "stellar_containment_chamber", "antimatter_collider_ring",
            "dimensional_rift_gate", "kinetic_orbital_lance" };

    private OriginalScreenServerGameTests() {}

    @GameTest(template = "empty_16", batch = "original_screens", timeoutTicks = 200)
    public static void everyOriginalScreenMountsOnTheServer(GameTestHelper h) {
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "original_screens"));
        BlockPos pos = new BlockPos(1, 2, 1);
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (String id : ORIGINALS) {
            if (!(GTRegistries.MACHINES
                    .get(new ResourceLocation("gtna", id)) instanceof MultiblockMachineDefinition def)) {
                wrong.add(id + ": not registered");
                continue;
            }
            h.setBlock(pos, def.getBlock().defaultBlockState());
            try {
                var machine = ((IMachineBlockEntity) h.getBlockEntity(pos)).getMetaMachine();
                if (machine instanceof IUIHolder holder && holder.createUI(player) == null)
                    wrong.add(id + ": no screen");
                checked++;
            } catch (Throwable t) {
                wrong.add(id + ": " + t);
            }
            h.setBlock(pos, Blocks.AIR.defaultBlockState());
        }
        h.assertTrue(wrong.isEmpty() && checked == ORIGINALS.length, "screens that fail on the server: " + wrong);
        h.succeed();
    }
}

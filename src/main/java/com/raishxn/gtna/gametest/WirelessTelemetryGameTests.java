package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.common.WirelessSteamHudSync;
import com.raishxn.gtna.common.data.GTNAMachines;
import com.raishxn.gtna.common.data.NexusEnergyNetwork;
import com.raishxn.gtna.common.data.SteamNetworkData;
import com.raishxn.gtna.common.machine.multiblock.part.steam.WirelessSteamInputHatch;
import com.raishxn.gtna.common.machine.multiblock.part.steam.WirelessSteamOutputHatch;
import com.typeomega.lib.data.Int128;

import java.math.BigInteger;
import java.util.UUID;

@GameTestHolder("gtna")
@PrefixGameTestTemplate(false)
public final class WirelessTelemetryGameTests {

    private WirelessTelemetryGameTests() {}

    @GameTest(template = "empty_16", timeoutTicks = 40)
    public static void wirelessReplacementReportAndTtl(GameTestHelper h) {
        var network = new SteamNetworkData();
        UUID owner = UUID.randomUUID(), other = UUID.randomUUID();
        var pos = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
        var nether = GlobalPos.of(Level.NETHER, BlockPos.ZERO);
        var info = network.reportConnection(owner, pos, false, false, 0);
        info.lastTransferAmount = 10;
        h.assertTrue(network.reportConnection(owner, pos, false, false, 40) == info && info.lastTransferAmount == 10,
                "an identical heartbeat at the TTL boundary keeps its history");
        var upgraded = network.reportConnection(owner, pos, false, true, 41);
        h.assertTrue(upgraded != info && upgraded.isSteel && !upgraded.isInput && upgraded.lastTransferTick == -1,
                "an upgrade must not inherit the bronze hatch's transfer");
        var input = network.reportConnection(owner, pos, true, true, 42);
        input.tankCapacity = 1000;
        network.reportConnection(owner, nether, true, false, 42).tankCapacity = 600;
        h.assertTrue(network.countActiveInputsWithSpace(owner, 82, 40) == 2 &&
                network.getActiveConnections(other, 82, 40).isEmpty(), "isolate owners and dimensions at tick 40");
        var replaced = network.reportConnection(owner, pos, false, true, 83);
        h.assertTrue(!replaced.isInput && network.countActiveInputsWithSpace(owner, 83, 40) == 0,
                "a reverse replacement before stale pruning must not count as an input");
        h.assertTrue(network.getActiveConnections(owner, 83, 40).size() == 1, "unloaded dimension expires at 41");
        var reloaded = network.reportConnection(owner, pos, false, true, 124);
        h.assertTrue(reloaded != replaced, "a report after expiry must start clean, even when queried afterwards");
        for (boolean queryBefore : new boolean[] { true, false }) {
            var ordered = new SteamNetworkData();
            ordered.reportConnection(owner, pos, false, false, 0);
            ordered.reportConnection(owner, nether, true, false, 40).tankCapacity = 600;
            if (queryBefore) ordered.getActiveConnections(owner, 41, 40);
            ordered.reportConnection(owner, pos, true, true, 41).tankCapacity = 1000;
            h.assertTrue(ordered.countActiveInputsWithSpace(owner, 41, 40) == 2,
                    "replacement at tick 41 must not depend on whether a query pruned the old role first");
        }
        h.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 40)
    public static void wirelessReplacementUpdatesHudAndActualPull(GameTestHelper h) {
        var level = h.getLevel();
        UUID owner = UUID.randomUUID();
        var p = new BlockPos(1, 1, 1);
        var q = new BlockPos(3, 1, 1);
        h.setBlock(p, GTNAMachines.WIRELESS_STEAM_OUTPUT_HATCH.getBlock());
        var output = (WirelessSteamOutputHatch) ((MetaMachineBlockEntity) h.getBlockEntity(p)).getMetaMachine();
        output.setOwnerUUID(owner);
        output.serverTick();
        h.setBlock(q, GTNAMachines.WIRELESS_STEAM_INPUT_HATCH.getBlock());
        var b = (WirelessSteamInputHatch) ((MetaMachineBlockEntity) h.getBlockEntity(q)).getMetaMachine();
        b.setOwnerUUID(owner);
        b.serverTick();
        h.setBlock(p, GTNAMachines.WIRELESS_STEAM_INPUT_HATCH_STEEL.getBlock());
        var a = (WirelessSteamInputHatch) ((MetaMachineBlockEntity) h.getBlockEntity(p)).getMetaMachine();
        a.setOwnerUUID(owner);
        a.serverTick();
        var network = SteamNetworkData.get(level);
        var hud = WirelessSteamHudSync.snapshot(level, owner);
        h.assertTrue(hud.getInputHatches() == 2 && hud.getOutputHatches() == 0, "HUD must count the new input");
        h.assertTrue(network.getActiveConnections(owner, level.getGameTime(), 40).stream().anyMatch(
                i -> i.isSteel && i.isInput && i.tankCapacity == a.tank.getTankCapacity(0)), "steel capacity");
        network.setSteam(owner, 1000);
        a.serverTick();
        b.serverTick();
        h.assertTrue(a.tank.getFluidInTank(0).getAmount() == 500 && b.tank.getFluidInTank(0).getAmount() == 250 &&
                network.getSteam(owner) == 250, "second pull uses the remaining pool, without loss or duplication");
        network.setSteam(owner, Long.MAX_VALUE);
        long initial = a.tank.getFluidInTank(0).getAmount();
        long room = Math.min(a.getTransferRate(), a.tank.getTankCapacity(0) - initial);
        a.serverTick();
        h.assertTrue(a.tank.getFluidInTank(0).getAmount() == initial + room &&
                Long.MAX_VALUE - network.getSteam(owner) == room, "max balance must not stall a bounded input");
        h.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 40)
    public static void wirelessIdleSnapshotsExpireWithoutChangingEnergy(GameTestHelper h) {
        var network = new NexusEnergyNetwork();
        var level = h.getLevel();
        UUID owner = UUID.randomUUID();
        var pos = GlobalPos.of(level.dimension(), h.absolutePos(BlockPos.ZERO));
        long tick = level.getGameTime();
        network.setExactEnergy(owner, BigInteger.valueOf(600));
        network.recordLegacySourceLoss(owner, new Int128(8), level);
        network.reportConnection(owner, pos, true, 1, 1, "test", new Int128(8), level);
        network.refreshTelemetry(owner, tick);
        h.assertTrue(network.getCurrentLossPerTick(owner).longValue() == 8, "read must not close the active tick");
        network.refreshTelemetry(owner, tick + 1);
        network.refreshTelemetry(owner, tick + 1);
        h.assertTrue(network.getLastLossPerTick(owner).longValue() == 8, "double reads cannot roll the rate twice");
        network.refreshTelemetry(owner, tick + 100);
        h.assertTrue(network.getLastLossPerTick(owner).isZero() && network.getConnections(owner).containsKey(pos),
                "idle rates become zero but the connection remains at the TTL boundary");
        network.refreshTelemetry(owner, tick + 101);
        h.assertTrue(network.getConnections(owner).isEmpty() &&
                network.getExactEnergy(owner).equals(BigInteger.valueOf(600)), "expiry must not touch the balance");
        h.succeed();
    }
}

package com.raishxn.gtna.common.machine.electric;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.TieredEnergyMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableEnergyContainer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Powers the GT single-block machines around it without cables: every machine of its tier or below in the loaded
 * chunks it covers gets energy each tick, up to what that machine takes in a tick. Covering costs energy too.
 * <p>
 * EN: LV covers a 2x2 of chunks (its own chunk and the ones east, south and south-east of it); MV covers the 5x5
 * centred on its chunk. Upkeep is an eighth of the tier voltage per covered chunk per tick, so covering is never free.
 * Idea from GTL Enhanced's wireless charger; this code is GTNA's own.
 * <p>
 * PT: O LV cobre 2x2 chunks (o próprio e os a leste, sul e sudeste); o MV cobre os 5x5 centrados no seu chunk. A
 * manutenção é um oitavo da tensão do tier por chunk coberto por tick, para cobrir nunca sair de graça. Ideia do
 * carregador sem fio do GTL Enhanced; o código é do GTNA.
 * <p>
 * ZH: LV 覆盖 2x2 区块（自身及其东、南、东南区块）；MV 覆盖以自身区块为中心的 5x5。维持费用为每个覆盖区块每 tick
 * 消耗该等级电压的八分之一，覆盖从不免费。灵感来自 GTL Enhanced 的无线充电器；代码为 GTNA 原创。
 */
public class WirelessChargerMachine extends TieredEnergyMachine {

    public static final int SCAN_INTERVAL = 100;
    private static final long INPUT_AMPS = 16;

    private final List<IEnergyContainer> targets = new ArrayList<>();
    @Nullable
    private TickableSubscription tickSub;
    private long lastDelivered;

    public WirelessChargerMachine(IMachineBlockEntity holder, int tier, Object... args) {
        super(holder, tier, args);
    }

    /** Side of the covered square in chunks. */
    public static int chunkSpan(int tier) {
        return tier <= GTValues.LV ? 2 : 5;
    }

    /** Energy per tick spent just to keep the square covered. */
    public static long upkeep(int tier) {
        int span = chunkSpan(tier);
        return GTValues.V[tier] / 8 * span * span;
    }

    @Override
    protected NotifiableEnergyContainer createEnergyContainer(Object... args) {
        long v = GTValues.V[tier];
        return NotifiableEnergyContainer.receiverContainer(this, v * 256L, v, INPUT_AMPS);
    }

    @Override
    protected long getMaxInputOutputAmperage() {
        return INPUT_AMPS;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) tickSub = subscribeServerTick(tickSub, this::tick);
    }

    @Override
    public void onUnload() {
        super.onUnload();
        if (tickSub != null) {
            tickSub.unsubscribe();
            tickSub = null;
        }
        targets.clear();
    }

    private void tick() {
        if (!(getLevel() instanceof ServerLevel level)) return;
        if (getOffsetTimer() % SCAN_INTERVAL == 0) scan(level);
        long upkeep = upkeep(tier);
        if (energyContainer.getEnergyStored() < upkeep) {
            lastDelivered = 0;
            return;
        }
        energyContainer.changeEnergy(-upkeep);
        long delivered = 0;
        for (IEnergyContainer target : targets) {
            long budget = energyContainer.getEnergyStored();
            if (budget <= 0) break;
            long give = Math.min(budget, Math.min(target.getEnergyCanBeInserted(),
                    target.getInputVoltage() * Math.max(1, target.getInputAmperage())));
            if (give <= 0) continue;
            long added = target.changeEnergy(give);
            energyContainer.changeEnergy(-added);
            delivered += added;
        }
        lastDelivered = delivered;
    }

    /** Finds the machines in the covered loaded chunks; only chunks already loaded are looked at. */
    public void scan(ServerLevel level) {
        targets.clear();
        ChunkPos own = new ChunkPos(getPos());
        int span = chunkSpan(tier);
        int from = span == 2 ? 0 : -span / 2;
        for (int dx = from; dx < from + span; dx++) {
            for (int dz = from; dz < from + span; dz++) {
                int cx = own.x + dx, cz = own.z + dz;
                if (!level.hasChunk(cx, cz)) continue;
                for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                    IEnergyContainer target = target(be);
                    if (target != null) targets.add(target);
                }
            }
        }
    }

    @Nullable
    private IEnergyContainer target(BlockEntity be) {
        if (!(be instanceof IMachineBlockEntity holder)) return null;
        if (!(holder.getMetaMachine() instanceof TieredEnergyMachine machine)) return null;
        if (machine == this || machine instanceof WirelessChargerMachine || machine instanceof IMultiPart) return null;
        if (machine.getTier() > tier) return null;
        IEnergyContainer container = machine.energyContainer;
        return container.getInputVoltage() > 0 ? container : null;
    }

    public int targetCount() {
        return targets.size();
    }

    public long lastDelivered() {
        return lastDelivered;
    }
}

package com.raishxn.gtna.common.pipelike.universal;

import com.gregtechceu.gtceu.api.blockentity.PipeBlockEntity;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.transfer.fluid.IFluidHandlerModifiable;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Universal Pipe logic, reimplemented on Forge item and fluid handlers (GTOCore routes through its own AE2 fork).
 * Whatever enters a face goes to the nearest ends of the net, rotating the start so ends share the flow, up to the
 * pipe's per-second rate. A face blocked with shift + wrench marks its neighbour as a source: the pipe pulls from it.
 */
public class UniversalPipeBlockEntity extends PipeBlockEntity<UniversalPipeType, UniversalPipeProperties> {

    private WeakReference<UniversalPipeNet> currentNet = new WeakReference<>(null);
    private long windowStart;
    private long itemsMoved;
    private long fluidMoved;
    private int rotation;
    private boolean routing;
    @Nullable
    private TickableSubscription pullTick;

    public UniversalPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public UniversalPipeNet getUniversalNet() {
        if (!(level instanceof ServerLevel serverLevel)) return null;
        var net = currentNet.get();
        if (net != null && net.isValid() && net.containsNode(getBlockPos())) return net;
        net = ((UniversalPipeBlock) getPipeBlock()).getWorldPipeNet(serverLevel).getNetFromPos(getBlockPos());
        if (net != null) currentNet = new WeakReference<>(net);
        return net;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == GTCapability.CAPABILITY_COVERABLE) {
            return GTCapability.CAPABILITY_COVERABLE.orEmpty(cap, LazyOptional.of(this::getCoverContainer));
        } else if (cap == GTCapability.CAPABILITY_TOOLABLE) {
            return GTCapability.CAPABILITY_TOOLABLE.orEmpty(cap, LazyOptional.of(() -> this));
        }
        if (side != null && level != null && !level.isClientSide && isConnected(side)) {
            var cover = getCoverContainer().getCoverAtSide(side);
            if (cap == ForgeCapabilities.ITEM_HANDLER) {
                IItemHandlerModifiable handler = new Items(side);
                return ForgeCapabilities.ITEM_HANDLER.orEmpty(cap,
                        LazyOptional.of(() -> cover != null ? cover.getItemHandlerCap(handler) : handler));
            }
            if (cap == ForgeCapabilities.FLUID_HANDLER) {
                IFluidHandlerModifiable handler = new Fluids(side);
                return ForgeCapabilities.FLUID_HANDLER.orEmpty(cap,
                        LazyOptional.of(() -> cover != null ? cover.getFluidHandlerCap(handler) : handler));
            }
        }
        return super.getCapability(cap, side);
    }

    @Override
    public boolean canAttachTo(Direction side) {
        if (level == null) return false;
        return UniversalPipeBlock.hasStorage(level.getBlockEntity(getBlockPos().relative(side)), side.getOpposite());
    }

    // --- per-second rate ---

    private void updateWindow() {
        long now = level == null ? 0 : level.getGameTime();
        long dif = now - windowStart;
        if (dif >= 20 || dif < 0) {
            itemsMoved = 0;
            fluidMoved = 0;
            windowStart = now;
        }
    }

    private long itemBudget() {
        updateWindow();
        return Math.max(0, getNodeData().itemsPerSecond() - itemsMoved);
    }

    private long fluidBudget() {
        updateWindow();
        return Math.max(0, getNodeData().fluidPerSecond() - fluidMoved);
    }

    private List<UniversalRoutePath> routes(Direction entry) {
        var net = getUniversalNet();
        return net == null ? List.of() : net.getNetData(getBlockPos(), entry);
    }

    // --- auto-connection ---

    // EN: GT pipes only connect to blocks that were there when the pipe was placed, so a row of machines set on top of
    // an existing line was fed by none of them (or only the one already there). A face that gains a block with items
    // or fluids now connects once; a face the player disconnected with a wrench stays disconnected, because its
    // storage was already seen when the chunk loaded.
    // PT: Os canos GT só ligam aos blocos que já estavam lá quando o cano foi posto, então uma fileira de máquinas
    // posta sobre uma linha existente não recebia nada (ou só a que já estava). Um lado que ganha um bloco com itens ou
    // fluidos agora liga uma vez; um lado que o jogador desligou com a chave continua desligado, porque o inventário
    // dele já tinha sido visto quando o chunk carregou.
    // ZH: GT 管道只连接放置管道时已存在的方块，因此放在现有管道上的一排机器都收不到（或只有原本就在的那台）。现在某一面新出现
    // 带物品或流体的方块时会连接一次；玩家用扳手断开的面保持断开，因为区块加载时已记录过它的存储。
    private int storageSeen = -1;

    private int storageFaces() {
        int mask = 0;
        if (level == null) return 0;
        for (Direction d : Direction.values()) {
            if (UniversalPipeBlock.hasStorage(level.getBlockEntity(getBlockPos().relative(d)), d.getOpposite())) {
                mask |= 1 << d.ordinal();
            }
        }
        return mask;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) storageSeen = storageFaces();
    }

    /** Connects {@code face} if a block with items or fluids just appeared there. */
    public void autoConnect(Direction face) {
        if (level == null || level.isClientSide) return;
        int now = storageFaces();
        if (storageSeen == -1) storageSeen = now;
        int bit = 1 << face.ordinal();
        if ((now & bit) != 0 && (storageSeen & bit) == 0 && !isConnected(face)) setConnection(face, true, false);
        storageSeen = now;
    }

    // --- routing ---

    /** Sends a stack in through {@code entry}; returns what is left. */
    ItemStack routeItems(Direction entry, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || routing || level == null) return stack;
        int allowed = (int) Math.min(stack.getCount(), itemBudget());
        if (allowed <= 0) return stack;
        var routes = routes(entry);
        if (routes.isEmpty()) return stack;
        routing = true;
        ItemStack left = ItemHandlerHelper.copyStackWithSize(stack, allowed);
        int start = Math.floorMod(rotation, routes.size());
        for (int i = 0; i < routes.size() && !left.isEmpty(); i++) {
            var handler = routes.get((start + i) % routes.size()).items(level);
            if (handler != null) left = ItemHandlerHelper.insertItemStacked(handler, left, simulate);
        }
        routing = false;
        int moved = allowed - left.getCount();
        if (!simulate && moved > 0) {
            itemsMoved += moved;
            rotation++;
        }
        return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - moved);
    }

    /** Sends fluid in through {@code entry}; returns the mB accepted. */
    int routeFluid(Direction entry, FluidStack fluid, IFluidHandler.FluidAction action) {
        if (fluid.isEmpty() || routing || level == null) return 0;
        int allowed = (int) Math.min(fluid.getAmount(), fluidBudget());
        if (allowed <= 0) return 0;
        var routes = routes(entry);
        if (routes.isEmpty()) return 0;
        routing = true;
        int moved = 0;
        int start = Math.floorMod(rotation, routes.size());
        for (int i = 0; i < routes.size() && moved < allowed; i++) {
            var handler = routes.get((start + i) % routes.size()).fluids(level);
            if (handler == null) continue;
            var part = fluid.copy();
            part.setAmount(allowed - moved);
            moved += handler.fill(part, action);
        }
        routing = false;
        if (action.execute() && moved > 0) {
            fluidMoved += moved;
            rotation++;
        }
        return moved;
    }

    // --- pull mode: blocked faces are sources ---

    @Override
    public void setBlocked(Direction side, boolean isBlocked) {
        super.setBlocked(side, isBlocked);
        updatePullTick();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null && !level.isClientSide) {
            level.getServer().tell(new net.minecraft.server.TickTask(0, this::updatePullTick));
        }
    }

    private void updatePullTick() {
        if (level == null || level.isClientSide) return;
        boolean any = getBlockedConnections() != 0;
        if (any && pullTick == null) {
            pullTick = subscribeServerTick(this::pull);
        } else if (!any && pullTick != null) {
            unsubscribe(pullTick);
            pullTick = null;
        }
    }

    private void pull() {
        // EN: Every 5 ticks is enough: the per-second rate caps the flow anyway.
        // PT: A cada 5 ticks basta: o limite por segundo segura o fluxo de qualquer forma.
        // ZH: 每 5 tick 一次即可：每秒速率上限本就限制流量。
        if (level == null || getOffsetTimer() % 5 != 0) return;
        for (Direction side : GTUtil.DIRECTIONS) {
            if (!isBlocked(side) || !isConnected(side)) continue;
            var source = level.getBlockEntity(getBlockPos().relative(side));
            if (source == null || source instanceof UniversalPipeBlockEntity) continue;
            var items = source.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).resolve();
            if (items.isPresent()) pullItems(side, items.get());
            var fluids = source.getCapability(ForgeCapabilities.FLUID_HANDLER, side.getOpposite()).resolve();
            if (fluids.isPresent()) pullFluid(side, fluids.get());
        }
    }

    private void pullItems(Direction side, IItemHandler source) {
        for (int slot = 0; slot < source.getSlots() && itemBudget() > 0; slot++) {
            var peek = source.extractItem(slot, (int) Math.min(64, itemBudget()), true);
            if (peek.isEmpty()) continue;
            int accepted = peek.getCount() - routeItems(side, peek, true).getCount();
            if (accepted <= 0) continue;
            var taken = source.extractItem(slot, accepted, false);
            var rest = routeItems(side, taken, false);
            if (!rest.isEmpty()) ItemHandlerHelper.insertItemStacked(source, rest, false);
        }
    }

    private void pullFluid(Direction side, IFluidHandler source) {
        long budget = fluidBudget();
        if (budget <= 0) return;
        var peek = source.drain((int) Math.min(Integer.MAX_VALUE, budget), IFluidHandler.FluidAction.SIMULATE);
        if (peek.isEmpty()) return;
        int accepted = routeFluid(side, peek, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return;
        var part = peek.copy();
        part.setAmount(accepted);
        var drained = source.drain(part, IFluidHandler.FluidAction.EXECUTE);
        routeFluid(side, drained, IFluidHandler.FluidAction.EXECUTE);
    }

    // --- handlers exposed on each face ---

    private final class Items implements IItemHandlerModifiable {

        private final Direction side;

        private Items(Direction side) {
            this.side = side;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            if (isBlocked(side)) return stack;
            return routeItems(side, stack, simulate);
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return true;
        }

        @Override
        public void setStackInSlot(int slot, @NotNull ItemStack stack) {}
    }

    private final class Fluids implements IFluidHandlerModifiable {

        private final Direction side;

        private Fluids(Direction side) {
            this.side = side;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return (int) Math.min(Integer.MAX_VALUE, getNodeData().fluidPerSecond());
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (isBlocked(side)) return 0;
            return routeFluid(side, resource, action);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public void setFluidInTank(int tank, FluidStack stack) {}

        @Override
        public boolean supportsDrain(int tank) {
            return false;
        }
    }
}

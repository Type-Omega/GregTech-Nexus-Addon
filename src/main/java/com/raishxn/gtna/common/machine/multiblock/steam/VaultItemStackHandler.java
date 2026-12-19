package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;

import net.minecraft.world.item.ItemStack;

/**
 * Item handler that allows large per-slot stacks, so the Steam Item Vault can hold millions of items
 * in a bounded number of slots.
 */
public class VaultItemStackHandler extends CustomItemStackHandler {

    private final int slotLimit;

    public VaultItemStackHandler(int size, int slotLimit) {
        super(size);
        this.slotLimit = slotLimit;
    }

    @Override
    public int getSlotLimit(int slot) {
        return slotLimit;
    }

    @Override
    protected int getStackLimit(int slot, ItemStack stack) {
        return slotLimit;
    }

    /**
     * Inserts {@code stack} by filling matching non-empty slots up to {@link #slotLimit} first,
     * then placing any remainder in the first empty slot. Returns the uninserted remainder.
     */
    public ItemStack insertMerged(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack.copy();
        for (int i = 0; i < getSlots() && !remaining.isEmpty(); i++) {
            ItemStack existing = getStackInSlot(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, remaining)) {
                continue;
            }
            int space = slotLimit - existing.getCount();
            if (space <= 0) {
                continue;
            }
            int toMove = Math.min(space, remaining.getCount());
            if (!simulate) {
                existing.grow(toMove);
                setStackInSlot(i, existing);
            }
            remaining.shrink(toMove);
        }
        for (int i = 0; i < getSlots() && !remaining.isEmpty(); i++) {
            if (!getStackInSlot(i).isEmpty()) {
                continue;
            }
            int toMove = Math.min(slotLimit, remaining.getCount());
            if (!simulate) {
                ItemStack placed = remaining.copy();
                placed.setCount(toMove);
                setStackInSlot(i, placed);
            }
            remaining.shrink(toMove);
        }
        return remaining;
    }

    public int countDistinct() {
        int count = 0;
        for (int i = 0; i < getSlots(); i++) {
            if (!getStackInSlot(i).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public long countTotal() {
        long total = 0;
        for (int i = 0; i < getSlots(); i++) {
            ItemStack stack = getStackInSlot(i);
            if (!stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public boolean containsMatching(ItemStack candidate) {
        if (candidate.isEmpty()) {
            return false;
        }
        for (int i = 0; i < getSlots(); i++) {
            ItemStack existing = getStackInSlot(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Serializes vault slots storing the real count as an int and a count=1 ItemStack prototype,
     * because vanilla ItemStack NBT truncates Count to a signed byte (-128..127).
     */
    @Override
    public net.minecraft.nbt.CompoundTag serializeNBT() {
        net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < getSlots(); i++) {
            ItemStack stack = getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack proto = stack.copy();
            proto.setCount(1);
            net.minecraft.nbt.CompoundTag entry = new net.minecraft.nbt.CompoundTag();
            entry.putInt("Slot", i);
            entry.putInt("RealCount", stack.getCount());
            entry.put("Item", proto.save(new net.minecraft.nbt.CompoundTag()));
            items.add(entry);
        }
        net.minecraft.nbt.CompoundTag root = new net.minecraft.nbt.CompoundTag();
        root.putInt("Size", getSlots());
        root.put("VaultItems", items);
        return root;
    }

    @Override
    public void deserializeNBT(net.minecraft.nbt.CompoundTag nbt) {
        int size = nbt.contains("Size", net.minecraft.nbt.Tag.TAG_INT) ? nbt.getInt("Size") : getSlots();
        setSize(Math.max(size, getSlots()));
        for (int i = 0; i < getSlots(); i++) {
            setStackInSlot(i, ItemStack.EMPTY);
        }
        if (nbt.contains("VaultItems", net.minecraft.nbt.Tag.TAG_LIST)) {
            net.minecraft.nbt.ListTag list = nbt.getList("VaultItems", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                net.minecraft.nbt.CompoundTag entry = list.getCompound(i);
                int slot = entry.getInt("Slot");
                int count = entry.getInt("RealCount");
                ItemStack proto = ItemStack.of(entry.getCompound("Item"));
                if (slot >= 0 && slot < getSlots() && !proto.isEmpty() && count > 0) {
                    proto.setCount(Math.min(count, slotLimit));
                    setStackInSlot(slot, proto);
                }
            }
        }
        onLoad();
    }
}

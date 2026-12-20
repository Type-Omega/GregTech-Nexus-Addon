package com.raishxn.gtna.common.machine.multiblock.steam;

import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;
import com.lowdragmc.lowdraglib.gui.widget.Widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Native mini-AE2 style panel for the {@link SteamItemVaultMachine}.
 * Synchronizes entries as (count=1 ItemStack, int realCount) so large vault stacks never overflow
 * vanilla/Netty byte limits.
 */
public class SteamVaultPanelWidget extends Widget {

    private static final int COLS = 9;
    private static final int VISIBLE_ROWS = 4;
    private static final int SLOT_SIZE = 18;
    private static final int UPDATE_SYNC = 1;
    private static final int ACTION_EXTRACT = 1;
    private static final int ACTION_DEPOSIT_CARRIED = 2;

    private final SteamItemVaultMachine vault;
    private final List<Entry> entries = new ArrayList<>();
    private final List<Entry> filtered = new ArrayList<>();

    private String searchQuery = "";
    private boolean sortByName = false;
    private int scrollRow = 0;
    private int lastChecksum = Integer.MIN_VALUE;

    private int distinctCount = 0;
    private long totalCount = 0;

    public record Entry(int slotIndex, ItemStack proto, int count) {}

    public SteamVaultPanelWidget(SteamItemVaultMachine vault, int x, int y) {
        super(x, y, COLS * SLOT_SIZE, VISIBLE_ROWS * SLOT_SIZE);
        this.vault = vault;
    }

    public void setSearchQuery(String query) {
        this.searchQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        this.scrollRow = 0;
        rebuildFiltered();
    }

    public void toggleSort() {
        this.sortByName = !this.sortByName;
        rebuildFiltered();
    }

    public boolean isSortByName() {
        return sortByName;
    }

    public int getDistinctCount() {
        return distinctCount;
    }

    public long getTotalCount() {
        return totalCount;
    }

    private int computeChecksum() {
        int hash = 1;
        var storage = vault.getVaultHandler();
        for (int i = 0; i < storage.getSlots(); i++) {
            ItemStack s = storage.getStackInSlot(i);
            if (!s.isEmpty()) {
                hash = 31 * hash + i;
                hash = 31 * hash + s.getItem().hashCode();
                hash = 31 * hash + s.getCount();
                if (s.hasTag()) {
                    hash = 31 * hash + s.getTag().hashCode();
                }
            }
        }
        return hash;
    }

    private CompoundTag buildSnapshotTag() {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        var storage = vault.getVaultHandler();
        int distinct = 0;
        long total = 0;
        for (int i = 0; i < storage.getSlots(); i++) {
            ItemStack s = storage.getStackInSlot(i);
            if (s.isEmpty()) {
                continue;
            }
            distinct++;
            total += s.getCount();
            // EN: serialize a count=1 prototype and store the real count separately to avoid byte truncation.
            // PT: serializa um protótipo count=1 e guarda a contagem real separada para evitar truncamento em byte.
            // ZH: 以 count=1 的原型序列化并单独保存真实数量，避免 byte 截断。
            ItemStack proto = s.copy();
            proto.setCount(1);
            CompoundTag entryTag = new CompoundTag();
            entryTag.putInt("s", i);
            entryTag.putInt("c", s.getCount());
            entryTag.put("i", proto.save(new CompoundTag()));
            list.add(entryTag);
        }
        distinctCount = distinct;
        totalCount = total;
        root.putInt("d", distinct);
        root.putLong("t", total);
        root.put("e", list);
        return root;
    }

    private void readSnapshotTag(CompoundTag root) {
        entries.clear();
        distinctCount = root.getInt("d");
        totalCount = root.getLong("t");
        ListTag list = root.getList("e", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entryTag = list.getCompound(i);
            int slot = entryTag.getInt("s");
            int count = entryTag.getInt("c");
            ItemStack proto = ItemStack.of(entryTag.getCompound("i"));
            if (!proto.isEmpty() && count > 0) {
                entries.add(new Entry(slot, proto, count));
            }
        }
        rebuildFiltered();
    }

    private void rebuildFiltered() {
        filtered.clear();
        for (Entry entry : entries) {
            if (searchQuery.isEmpty() || matchesSearch(entry.proto())) {
                filtered.add(entry);
            }
        }
        Comparator<Entry> comparator = sortByName
                ? Comparator.comparing(e -> e.proto().getHoverName().getString().toLowerCase(Locale.ROOT))
                : Comparator.comparingInt(Entry::count).reversed()
                        .thenComparing(e -> e.proto().getHoverName().getString().toLowerCase(Locale.ROOT));
        filtered.sort(comparator);
        int maxScroll = Math.max(0, (int) Math.ceil(filtered.size() / (double) COLS) - VISIBLE_ROWS);
        scrollRow = Mth.clamp(scrollRow, 0, maxScroll);
    }

    private boolean matchesSearch(ItemStack stack) {
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        if (name.contains(searchQuery)) {
            return true;
        }
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.toString().toLowerCase(Locale.ROOT).contains(searchQuery);
    }

    @Override
    public void writeInitialData(FriendlyByteBuf buffer) {
        super.writeInitialData(buffer);
        lastChecksum = computeChecksum();
        buffer.writeNbt(buildSnapshotTag());
    }

    @Override
    public void readInitialData(FriendlyByteBuf buffer) {
        super.readInitialData(buffer);
        CompoundTag tag = buffer.readNbt();
        if (tag != null) {
            readSnapshotTag(tag);
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        int checksum = computeChecksum();
        if (checksum != lastChecksum) {
            lastChecksum = checksum;
            CompoundTag tag = buildSnapshotTag();
            writeUpdateInfo(UPDATE_SYNC, buf -> buf.writeNbt(tag));
        }
    }

    @Override
    public void readUpdateInfo(int id, FriendlyByteBuf buffer) {
        if (id == UPDATE_SYNC) {
            CompoundTag tag = buffer.readNbt();
            if (tag != null) {
                readSnapshotTag(tag);
            }
            return;
        }
        super.readUpdateInfo(id, buffer);
    }

    @Override
    public void handleClientAction(int id, FriendlyByteBuf buffer) {
        if (gui == null || gui.entityPlayer == null) {
            return;
        }
        Player player = gui.entityPlayer;
        if (!vault.isFormed()) {
            return;
        }
        if (id == ACTION_EXTRACT) {
            int slot = buffer.readVarInt();
            int button = buffer.readVarInt();
            boolean shift = buffer.readBoolean();
            handleExtract(player, slot, button, shift);
            return;
        }
        if (id == ACTION_DEPOSIT_CARRIED) {
            handleDepositCarried(player);
            return;
        }
        super.handleClientAction(id, buffer);
    }

    private void handleExtract(Player player, int slot, int button, boolean shift) {
        var storage = vault.getVaultHandler();
        if (slot < 0 || slot >= storage.getSlots()) {
            return;
        }
        ItemStack existing = storage.getStackInSlot(slot);
        if (existing.isEmpty()) {
            return;
        }
        int maxStack = existing.getMaxStackSize();
        int request = button == 1 ? Math.max(1, Math.min(existing.getCount(), maxStack) / 2)
                : Math.min(existing.getCount(), maxStack);

        ItemStack extracted = storage.extractItem(slot, request, true);
        if (extracted.isEmpty()) {
            return;
        }
        if (shift) {
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(
                    new net.minecraftforge.items.wrapper.PlayerInvWrapper(player.getInventory()),
                    extracted.copy(), false);
            int moved = extracted.getCount() - remainder.getCount();
            if (moved > 0) {
                storage.extractItem(slot, moved, false);
            }
        } else {
            ItemStack carried = player.containerMenu.getCarried();
            if (carried.isEmpty()) {
                player.containerMenu.setCarried(storage.extractItem(slot, request, false));
            } else if (ItemStack.isSameItemSameTags(carried, extracted)) {
                int space = carried.getMaxStackSize() - carried.getCount();
                int take = Math.min(space, request);
                if (take > 0) {
                    ItemStack taken = storage.extractItem(slot, take, false);
                    carried.grow(taken.getCount());
                    player.containerMenu.setCarried(carried);
                }
            }
        }
        vault.markDirty();
    }

    private void handleDepositCarried(Player player) {
        ItemStack carried = player.containerMenu.getCarried();
        if (carried.isEmpty()) {
            return;
        }
        ItemStack remainder = vault.getVaultHandler().insertMerged(carried, false);
        player.containerMenu.setCarried(remainder);
        vault.markDirty();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseWheelMove(double mouseX, double mouseY, double delta) {
        if (!isMouseOverElement(mouseX, mouseY)) {
            return false;
        }
        int maxScroll = Math.max(0, (int) Math.ceil(filtered.size() / (double) COLS) - VISIBLE_ROWS);
        if (maxScroll <= 0) {
            return false;
        }
        int next = Mth.clamp(scrollRow + (delta > 0 ? -1 : 1), 0, maxScroll);
        if (next != scrollRow) {
            scrollRow = next;
            return true;
        }
        return false;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isMouseOverElement(mouseX, mouseY) || (button != 0 && button != 1)) {
            return false;
        }
        Player player = Minecraft.getInstance().player;
        if (player != null && !player.containerMenu.getCarried().isEmpty()) {
            writeClientAction(ACTION_DEPOSIT_CARRIED, buf -> {});
            return true;
        }
        Entry hovered = getEntryAt(mouseX, mouseY);
        if (hovered != null) {
            boolean shift = net.minecraft.client.gui.screens.Screen.hasShiftDown();
            writeClientAction(ACTION_EXTRACT, buf -> {
                buf.writeVarInt(hovered.slotIndex());
                buf.writeVarInt(button);
                buf.writeBoolean(shift);
            });
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private Entry getEntryAt(double mouseX, double mouseY) {
        int relX = (int) (mouseX - getPosition().x);
        int relY = (int) (mouseY - getPosition().y);
        if (relX < 0 || relY < 0 || relX >= getSize().width || relY >= getSize().height) {
            return null;
        }
        int col = relX / SLOT_SIZE;
        int row = relY / SLOT_SIZE;
        int idx = (scrollRow + row) * COLS + col;
        if (idx >= 0 && idx < filtered.size()) {
            return filtered.get(idx);
        }
        return null;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.drawInBackground(graphics, mouseX, mouseY, partialTicks);
        int x0 = getPosition().x;
        int y0 = getPosition().y;
        Font font = Minecraft.getInstance().font;

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int sx = x0 + col * SLOT_SIZE;
                int sy = y0 + row * SLOT_SIZE;
                // Subtle bronze-tinted recessed cell
                graphics.fill(sx, sy, sx + SLOT_SIZE - 1, sy + SLOT_SIZE - 1, 0xFF3A322A);
                graphics.fill(sx + 1, sy + 1, sx + SLOT_SIZE - 2, sy + SLOT_SIZE - 2, 0xFF54493F);

                int idx = (scrollRow + row) * COLS + col;
                if (idx >= 0 && idx < filtered.size()) {
                    Entry entry = filtered.get(idx);
                    DrawerHelper.drawItemStack(graphics, entry.proto(), sx + 1, sy + 1, -1, null);
                    drawCompactCount(graphics, font, entry.count(), sx, sy);
                }

                if (mouseX >= sx && mouseX < sx + SLOT_SIZE && mouseY >= sy && mouseY < sy + SLOT_SIZE) {
                    graphics.fill(sx + 1, sy + 1, sx + SLOT_SIZE - 1, sy + SLOT_SIZE - 1, 0x60FFFFFF);
                }
            }
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInForeground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.drawInForeground(graphics, mouseX, mouseY, partialTicks);
        Entry hovered = getEntryAt(mouseX, mouseY);
        if (hovered != null && gui != null && gui.getModularUIGui() != null) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(hovered.proto().getHoverName());
            tooltip.add(Component.translatable("gtna.multiblock.vault.panel.count", hovered.count())
                    .withStyle(net.minecraft.ChatFormatting.GOLD));
            tooltip.add(Component.translatable("gtna.multiblock.vault.panel.hint")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            gui.getModularUIGui().setHoverTooltip(tooltip, ItemStack.EMPTY, null, null);
        }
    }

    @OnlyIn(Dist.CLIENT)
    private static void drawCompactCount(GuiGraphics graphics, Font font, int count, int sx, int sy) {
        String text = formatCompact(count);
        graphics.pose().pushPose();
        graphics.pose().translate(sx + 17, sy + 12, 200);
        graphics.pose().scale(0.55f, 0.55f, 1.0f);
        int width = font.width(text);
        graphics.drawString(font, text, -width, 0, 0xFFFFFF, true);
        graphics.pose().popPose();
    }

    public static String formatCompact(long value) {
        if (value >= 1_000_000) {
            return String.format(Locale.ROOT, "%.1fM", value / 1_000_000.0);
        }
        if (value >= 1_000) {
            return String.format(Locale.ROOT, "%.1fK", value / 1_000.0);
        }
        return Long.toString(value);
    }
}

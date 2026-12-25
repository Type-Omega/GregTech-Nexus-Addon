package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.UITemplate;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.IDropSaveMachine;
import com.gregtechceu.gtceu.api.machine.feature.IUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.TextFieldWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

import com.raishxn.gtna.client.renderer.GTNATextures;
import org.jetbrains.annotations.Nullable;

/**
 * Steam Item Vault: a standalone storage multiblock for the steam era with a native mini-AE2
 * search/extract panel built directly into the controller UI.
 * Extends {@link MultiblockControllerMachine} directly (no recipe logic or required steam hatch).
 */
public class SteamItemVaultMachine extends MultiblockControllerMachine implements IUIMachine, IDropSaveMachine {

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            SteamItemVaultMachine.class, MultiblockControllerMachine.MANAGED_FIELD_HOLDER);

    /** 256 slots x 64,000 per slot = 16,384,000 items. */
    public static final int SLOTS = 256;
    public static final int SLOT_LIMIT = 64_000;
    private static final int IMPORT_INTERVAL_TICKS = 5;

    @Persisted
    private final NotifiableItemStackHandler vaultStorage;
    private final VaultItemStackHandler vaultHandler;

    @Nullable
    private TickableSubscription importSubscription;

    public SteamItemVaultMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
        this.vaultHandler = new VaultItemStackHandler(SLOTS, SLOT_LIMIT);
        this.vaultStorage = new NotifiableItemStackHandler(this, SLOTS, IO.BOTH, IO.BOTH,
                size -> vaultHandler);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    public NotifiableItemStackHandler getVaultStorage() {
        return vaultStorage;
    }

    public VaultItemStackHandler getVaultHandler() {
        return vaultHandler;
    }

    @Override
    public @Nullable IItemHandlerModifiable getItemHandlerCap(@Nullable Direction side, boolean useCoverCapability) {
        return isFormed() ? vaultHandler : null;
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        updateImportSubscription();
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        if (importSubscription != null) {
            importSubscription.unsubscribe();
            importSubscription = null;
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote() && isFormed()) {
            updateImportSubscription();
        }
    }

    @Override
    public void onUnload() {
        super.onUnload();
        if (importSubscription != null) {
            importSubscription.unsubscribe();
            importSubscription = null;
        }
    }

    private void updateImportSubscription() {
        if (!isRemote() && isFormed()) {
            importSubscription = subscribeServerTick(importSubscription, this::pullFromInputBuses);
        }
    }

    private void pullFromInputBuses() {
        if (!isFormed() || getOffsetTimer() % IMPORT_INTERVAL_TICKS != 0) {
            return;
        }
        boolean changed = false;
        for (var part : getParts()) {
            for (var handlerList : part.getRecipeHandlers()) {
                if (handlerList.getHandlerIO() != IO.IN) {
                    continue;
                }
                for (var cap : handlerList.getCapability(ItemRecipeCapability.CAP)) {
                    if (!(cap instanceof IItemHandler itemHandler)) {
                        continue;
                    }
                    changed |= pullAllFrom(itemHandler);
                }
            }
        }
        if (changed) {
            markDirty();
        }
    }

    private boolean pullAllFrom(IItemHandler source) {
        boolean movedAny = false;
        for (int i = 0; i < source.getSlots(); i++) {
            ItemStack sim = source.extractItem(i, 64, true);
            if (sim.isEmpty()) {
                continue;
            }
            ItemStack rem = vaultHandler.insertMerged(sim, true);
            int canInsert = sim.getCount() - rem.getCount();
            if (canInsert <= 0) {
                continue;
            }
            ItemStack extracted = source.extractItem(i, canInsert, false);
            if (!extracted.isEmpty()) {
                vaultHandler.insertMerged(extracted, false);
                movedAny = true;
            }
        }
        return movedAny;
    }

    /** Deposits matching player inventory items (or all non-hotbar items if {@code all} is true). */
    public void depositFromPlayer(Player player, boolean all) {
        if (!isFormed()) {
            return;
        }
        var inv = player.getInventory();
        int start = all ? 9 : 0;
        boolean changed = false;
        for (int i = start; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!all && !vaultHandler.containsMatching(stack)) {
                continue;
            }
            ItemStack rem = vaultHandler.insertMerged(stack, false);
            if (rem.getCount() != stack.getCount()) {
                inv.items.set(i, rem);
                changed = true;
            }
        }
        if (changed) {
            inv.setChanged();
            markDirty();
        }
    }

    @Override
    public boolean shouldOpenUI(Player player, InteractionHand hand, BlockHitResult hit) {
        return IUIMachine.super.shouldOpenUI(player, hand, hit);
    }

    @Override
    public ModularUI createUI(Player entityPlayer) {
        ModularUI ui = new ModularUI(176, 216, this, entityPlayer)
                .background(GuiTextures.BACKGROUND_STEAM.get(false))
                .widget(UITemplate.bindPlayerInventory(entityPlayer.getInventory(),
                        GuiTextures.SLOT_STEAM.get(false), 7, 134, true));

        ui.widget(new LabelWidget(7, 5, () -> self().getBlockState().getBlock().getDescriptionId()));

        if (!isFormed()) {
            ui.widget(new LabelWidget(7, 50,
                    () -> Component.translatable("gtceu.multiblock.invalid_structure")
                            .withStyle(ChatFormatting.RED).getString()));
            ui.widget(GTNATextures.logo(151, 107));
            return ui;
        }

        SteamVaultPanelWidget panel = new SteamVaultPanelWidget(this, 7, 36);
        // EN: client-only TextFieldWidget with null supplier so server ticks never wipe typed text and filtering runs live on the client.
        // PT: TextFieldWidget client-only com supplier nulo para o tick do servidor não apagar o texto digitado e o filtro rodar ao vivo no client.
        // ZH: 仅客户端的 TextFieldWidget 且 supplier 为空，避免服务端 tick 清空输入文本并在客户端实时过滤。
        TextFieldWidget search = new TextFieldWidget(7, 18, 108, 14, null, panel::setSearchQuery);
        search.setClientSideWidget();
        search.setMaxStringLength(64);
        search.setHoverTooltips(Component.translatable("gtna.multiblock.vault.panel.search"));

        ButtonWidget sortBtn = new ButtonWidget(118, 18, 22, 14, GuiTextures.BUTTON,
                click -> {
                    if (click.isRemote) {
                        panel.toggleSort();
                    }
                });
        sortBtn.setHoverTooltips(Component.translatable("gtna.multiblock.vault.panel.sort"));

        ButtonWidget depositBtn = new ButtonWidget(143, 18, 26, 14, GuiTextures.BUTTON,
                click -> {
                    if (!click.isRemote) {
                        depositFromPlayer(entityPlayer, click.isShiftClick);
                    }
                });
        depositBtn.setHoverTooltips(Component.translatable("gtna.multiblock.vault.panel.deposit"));

        WidgetGroup labels = new WidgetGroup(7, 112, 140, 16);
        labels.addWidget(new LabelWidget(0, 2, () -> panel.getDistinctCount() + "/" + SLOTS));
        labels.addWidget(new LabelWidget(56, 2, () -> SteamVaultPanelWidget.formatCompact(panel.getTotalCount())));

        return ui
                .widget(search)
                .widget(sortBtn)
                .widget(new LabelWidget(123, 21, () -> panel.isSortByName() ? "AZ" : "#"))
                .widget(depositBtn)
                .widget(new LabelWidget(150, 21, () -> "IN"))
                .widget(panel)
                .widget(labels)
                .widget(GTNATextures.logo(151, 107));
    }

    @Override
    public void saveToItem(CompoundTag tag) {
        tag.put("vault", vaultHandler.serializeNBT());
    }

    @Override
    public void loadFromItem(CompoundTag tag) {
        if (tag.contains("vault")) {
            vaultHandler.deserializeNBT(tag.getCompound("vault"));
        }
    }
}

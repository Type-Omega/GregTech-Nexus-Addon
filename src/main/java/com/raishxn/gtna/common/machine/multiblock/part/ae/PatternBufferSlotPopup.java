package com.raishxn.gtna.common.machine.multiblock.part.ae;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.IntInputWidget;

import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.PhantomSlotWidget;
import com.lowdragmc.lowdraglib.gui.widget.PhantomTankWidget;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.misc.FluidStorage;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.side.fluid.FluidStack;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import appeng.crafting.pattern.ProcessingPatternItem;

import java.util.List;
import java.util.Objects;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Draggable floating slot-configuration popup docked beside the Pattern Buffer main grid,
 * matching GTLCore/GTLAdditions' {@code MEPatternCatalystUIManager} 1:1 while exposing GTNA's
 * full per-slot configuration (ghost items/fluids, catalyst items/fluids, circuit, mode, cache).
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
final class PatternBufferSlotPopup extends WidgetGroup {

    private final GTNAMEPatternBufferPartMachine machine;
    private final Runnable onClose;
    private final ItemStackTransfer circuitPreviewInventory = new ItemStackTransfer(1);
    private final List<WidgetGroup> trays;
    private ButtonWidget modeSelectorButton;

    private double lastDeltaX;
    private double lastDeltaY;
    private boolean isDragging;

    PatternBufferSlotPopup(GTNAMEPatternBufferPartMachine machine, Runnable onClose) {
        super(PatternBufferLayout.POPUP_DOCK_X, PatternBufferLayout.POPUP_DOCK_Y,
                PatternBufferLayout.POPUP_WIDTH, PatternBufferLayout.POPUP_HEIGHT);
        this.machine = machine;
        this.onClose = onClose;
        setBackground(GuiTextures.BACKGROUND);
        setVisible(false);
        setActive(false);

        int x = PatternBufferLayout.POPUP_INNER_X;
        int wide = PatternBufferLayout.POPUP_INNER_WIDTH;

        addWidget(new LabelWidget(x, PatternBufferLayout.POPUP_HEADER_Y + 2,
                () -> machine.getSelectedSlot() >= 0 ?
                        Component.translatable("gtna.machine.pattern_buffer.selected_slot",
                                machine.getSelectedSlot() + 1).getString() :
                        Component.translatable("gtna.machine.pattern_buffer.no_slot_selected").getString()));
        addWidget(new ButtonWidget(PatternBufferLayout.POPUP_WIDTH - 20, PatternBufferLayout.POPUP_HEADER_Y, 12,
                PatternBufferLayout.POPUP_HEADER_HEIGHT,
                new GuiTextureGroup(GuiTextures.BUTTON, new TextTexture("x")), clickData -> {
                    if (!clickData.isRemote) onClose.run();
                }).setHoverTooltips(Component.translatable("gtna.machine.pattern_buffer.back")));

        int textBudget = Math.max(10, wide / 6 - 7);
        addWidget(new LabelWidget(x, PatternBufferLayout.POPUP_STATUS_Y,
                () -> Component.translatable("gtna.machine.pattern_buffer.derived_mode_short",
                        PatternBufferModeRegistry.compactDisplay(prettyMode(
                                machine.getSelectedConfig() == null ? "" :
                                        machine.getSelectedConfig().getDerivedModeId()),
                                textBudget))
                        .getString()));

        addWidget(new LabelWidget(x, PatternBufferLayout.POPUP_ITEM_LABEL_Y,
                () -> Component.translatable("gtna.machine.pattern_buffer.item_field").getString()));
        WidgetGroup itemTray = buildItemTray(x, PatternBufferLayout.POPUP_ITEM_TRAY_Y,
                new SelectedConfigItemTransfer());
        addWidget(itemTray);

        addWidget(new LabelWidget(x, PatternBufferLayout.POPUP_FLUID_LABEL_Y,
                () -> Component.translatable("gtna.machine.pattern_buffer.fluid_field").getString()));
        WidgetGroup fluidTray = buildFluidTray(x, PatternBufferLayout.POPUP_FLUID_TRAY_Y, false);
        addWidget(fluidTray);

        addWidget(new LabelWidget(x, PatternBufferLayout.POPUP_CATALYST_ITEM_LABEL_Y,
                () -> Component.translatable("gtna.machine.pattern_buffer.catalyst_item_field").getString()));
        WidgetGroup catalystItemTray = buildItemTray(x, PatternBufferLayout.POPUP_CATALYST_ITEM_TRAY_Y,
                new SelectedConfigCatalystItemTransfer());
        addWidget(catalystItemTray);

        addWidget(new LabelWidget(x, PatternBufferLayout.POPUP_CATALYST_FLUID_LABEL_Y,
                () -> Component.translatable("gtna.machine.pattern_buffer.catalyst_fluid_field").getString()));
        WidgetGroup catalystFluidTray = buildFluidTray(x, PatternBufferLayout.POPUP_CATALYST_FLUID_TRAY_Y, true);
        addWidget(catalystFluidTray);

        this.trays = List.of(itemTray, fluidTray, catalystItemTray, catalystFluidTray);

        addWidget(new IntInputWidget(x, PatternBufferLayout.POPUP_CIRCUIT_ROW_Y + 2, 46, 14,
                () -> machine.getSelectedConfig() == null ? -1 : machine.getSelectedConfig().getCircuitConfig(),
                value -> {
                    GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
                    if (config != null) {
                        config.setCircuitConfig(value);
                    }
                }).setMin(-1).setMax(32));
        addWidget(new SlotWidget(circuitPreviewInventory, 0, x + 50,
                PatternBufferLayout.POPUP_CIRCUIT_ROW_Y, false, false)
                .setCanPutItems(false)
                .setCanTakeItems(false)
                .setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT, GuiTextures.INT_CIRCUIT_OVERLAY))
                .setOnAddedTooltips((widget, tooltips) -> {
                    if (circuitPreviewInventory.getStackInSlot(0).isEmpty()) {
                        tooltips.add(Component.translatable("gtna.machine.pattern_buffer.no_circuit"));
                    }
                }));
        addWidget(new ButtonWidget(x + 72, PatternBufferLayout.POPUP_CIRCUIT_ROW_Y + 2, wide - 72,
                PatternBufferLayout.BUTTON_HEIGHT,
                new GuiTextureGroup(
                        GuiTextures.BUTTON,
                        new TextTexture(this::getCacheToggleText)
                                .setWidth(wide - 78)
                                .setType(TextTexture.TextType.ROLL)
                                .setDropShadow(false)),
                clickData -> {
                    if (!clickData.isRemote) machine.toggleSelectedCacheRecipe();
                }).setHoverTooltips(Component.translatable("gtna.machine.pattern_buffer.cache_toggle.tooltip")));

        modeSelectorButton = new ButtonWidget(x, PatternBufferLayout.POPUP_MODE_BUTTON_Y, wide,
                PatternBufferLayout.BUTTON_HEIGHT,
                new GuiTextureGroup(
                        GuiTextures.BUTTON,
                        new TextTexture(this::getSelectedModeButtonText)
                                .setWidth(wide - 6)
                                .setType(TextTexture.TextType.ROLL)
                                .setDropShadow(false)),
                clickData -> {
                    if (!clickData.isRemote) cycleSelectedMode();
                });
        modeSelectorButton.setHoverTooltips(Component.translatable("gtna.machine.pattern_buffer.mode_button.tooltip"));
        addWidget(modeSelectorButton);
    }

    void applySelectionState(boolean selected) {
        setVisible(selected);
        setActive(selected);
    }

    void refreshSelectedConfigPreview() {
        ItemStack stack = ItemStack.EMPTY;
        GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
        if (config != null) {
            ItemStack configuredCircuit = config.getCircuitStack();
            if (configuredCircuit != null) {
                stack = configuredCircuit;
            }
        }
        circuitPreviewInventory.setStackInSlot(0, stack);
        refreshModeSelector();
    }

    private WidgetGroup buildItemTray(int x, int y, ItemStackTransfer transfer) {
        WidgetGroup tray = new WidgetGroup(x, y, PatternBufferLayout.TRAY_WIDTH, PatternBufferLayout.TRAY_HEIGHT);
        tray.setBackground(GuiTextures.BACKGROUND_INVERSE);
        for (int slot = 0; slot < 9; slot++) {
            tray.addWidget(new PhantomSlotWidget(transfer, slot,
                    PatternBufferLayout.POPUP_PAD_IN + slot * PatternBufferLayout.GHOST_SLOT,
                    PatternBufferLayout.POPUP_PAD_IN)
                    .setClearSlotOnRightClick(true)
                    .setChangeListener(this::refreshSelectedConfigPreview)
                    .setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT, GuiTextures.FILTER_SLOT_OVERLAY)));
        }
        return tray;
    }

    private WidgetGroup buildFluidTray(int x, int y, boolean catalyst) {
        WidgetGroup tray = new WidgetGroup(x, y, PatternBufferLayout.TRAY_WIDTH, PatternBufferLayout.TRAY_HEIGHT);
        tray.setBackground(GuiTextures.BACKGROUND_INVERSE);
        for (int slot = 0; slot < 9; slot++) {
            FluidStorage storage = catalyst ? new CatalystFluidStorageProxy(slot) : new FluidStorageProxy(slot);
            tray.addWidget(new PhantomTankWidget(storage,
                    PatternBufferLayout.POPUP_PAD_IN + slot * PatternBufferLayout.GHOST_SLOT,
                    PatternBufferLayout.POPUP_PAD_IN,
                    PatternBufferLayout.GHOST_SLOT, PatternBufferLayout.GHOST_SLOT)
                    .setAllowClickFilled(true)
                    .setAllowClickDrained(true)
                    .setBackground(GuiTextures.FLUID_SLOT)
                    .setChangeListener(this::refreshSelectedConfigPreview));
        }
        return tray;
    }

    private String getCacheToggleText() {
        GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
        boolean enabled = config == null || config.isCacheRecipe();
        return Component.translatable(enabled ? "gtna.machine.pattern_buffer.cache_toggle.on" :
                "gtna.machine.pattern_buffer.cache_toggle.off").getString();
    }

    private void cycleSelectedMode() {
        GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
        if (config == null) return;
        List<PatternBufferModeRegistry.ModeOption> options = machine.getModeRegistry().getAvailableModeOptions();
        int currentIndex = getCurrentModeOptionIndex(options, config.getPreferredModeId());
        PatternBufferModeRegistry.ModeOption next = options.get((currentIndex + 1) % options.size());
        config.setPreferredModeId(next.id());
        refreshModeSelector();
    }

    private int getCurrentModeOptionIndex(List<PatternBufferModeRegistry.ModeOption> options,
                                          String preferredModeId) {
        String current = preferredModeId == null ? "" : preferredModeId.trim();
        for (int i = 0; i < options.size(); i++) {
            if (Objects.equals(options.get(i).id(), current)) return i;
        }
        return 0;
    }

    private String getSelectedModeButtonText() {
        GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
        if (config == null) {
            return Component.translatable("gtna.machine.pattern_buffer.mode.none").getString();
        }
        List<PatternBufferModeRegistry.ModeOption> options = machine.getModeRegistry().getAvailableModeOptions();
        return options.get(getCurrentModeOptionIndex(options, config.getPreferredModeId())).label();
    }

    private void refreshModeSelector() {
        if (modeSelectorButton == null) return;
        GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
        if (config == null) {
            modeSelectorButton.setActive(false);
            modeSelectorButton.setHoverTooltips(Component.translatable("gtna.machine.pattern_buffer.mode.none"));
            return;
        }
        modeSelectorButton.setActive(true);
        String preferredMode = config.getPreferredModeId().isBlank() ?
                Component.translatable("gtna.machine.pattern_buffer.mode.auto").getString() :
                config.getPreferredModeId();
        String derivedMode = config.getDerivedModeId().isBlank() ?
                Component.translatable("gtna.machine.pattern_buffer.mode.none").getString() :
                config.getDerivedModeId();
        modeSelectorButton.setHoverTooltips(
                Component.translatable("gtna.machine.pattern_buffer.mode_button.tooltip"),
                Component.translatable("gtna.machine.pattern_buffer.mode_button.current", preferredMode),
                Component.translatable("gtna.machine.pattern_buffer.mode_button.derived", derivedMode));
    }

    private static String prettyMode(String modeId) {
        if (modeId == null || modeId.isBlank()) return "";
        return PatternBufferModeRegistry.formatModeLabel(modeId);
    }

    // ------------------------------------------------------------------------------------------
    // 1:1 GTLCore MEPatternCatalystUIManager client-side dragging
    // ------------------------------------------------------------------------------------------

    private boolean isBackgroundHit(double mouseX, double mouseY) {
        if (!isMouseOverElement(mouseX, mouseY)) return false;
        for (WidgetGroup tray : trays) {
            if (tray.isMouseOverElement(mouseX, mouseY)) return false;
        }
        for (Widget w : widgets) {
            if (!(w instanceof LabelWidget) && !(w instanceof WidgetGroup) && w.isMouseOverElement(mouseX, mouseY)) {
                return false;
            }
        }
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        lastDeltaX = 0;
        lastDeltaY = 0;
        isDragging = false;
        if (isBackgroundHit(mouseX, mouseY)) {
            isDragging = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button) || isMouseOverElement(mouseX, mouseY);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        double dx = dragX + lastDeltaX;
        double dy = dragY + lastDeltaY;
        int ix = (int) dx;
        int iy = (int) dy;
        lastDeltaX = dx - ix;
        lastDeltaY = dy - iy;
        if (isDragging) {
            addSelfPosition(ix, iy);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        isDragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    // ------------------------------------------------------------------------------------------
    // Per-slot proxy transfers
    // ------------------------------------------------------------------------------------------

    private final class SelectedConfigItemTransfer extends ItemStackTransfer {

        private SelectedConfigItemTransfer() {
            super(9);
        }

        @Override
        public int getSlots() {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? 9 : config.getSpecialItems().getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? ItemStack.EMPTY : config.getSpecialItems().getStackInSlot(slot);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            if (config != null) config.getSpecialItems().setStackInSlot(slot, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate, boolean notifyChanges) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? stack : config.getSpecialItems().insertItem(slot, stack, simulate, notifyChanges);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate, boolean notifyChanges) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? ItemStack.EMPTY :
                    config.getSpecialItems().extractItem(slot, amount, simulate, notifyChanges);
        }

        @Override
        public int getSlotLimit(int slot) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? 64 : config.getSpecialItems().getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !(stack.getItem() instanceof ProcessingPatternItem);
        }
    }

    private final class SelectedConfigCatalystItemTransfer extends ItemStackTransfer {

        private SelectedConfigCatalystItemTransfer() {
            super(9);
        }

        @Override
        public int getSlots() {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? 9 : config.getCatalystItems().getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? ItemStack.EMPTY : config.getCatalystItems().getStackInSlot(slot);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            if (config != null) config.getCatalystItems().setStackInSlot(slot, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate, boolean notifyChanges) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? stack :
                    config.getCatalystItems().insertItem(slot, stack, simulate, notifyChanges);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate, boolean notifyChanges) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? ItemStack.EMPTY :
                    config.getCatalystItems().extractItem(slot, amount, simulate, notifyChanges);
        }

        @Override
        public int getSlotLimit(int slot) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? 64 : config.getCatalystItems().getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !(stack.getItem() instanceof ProcessingPatternItem);
        }
    }

    private final class CatalystFluidStorageProxy extends FluidStorage {

        private final int slot;

        private CatalystFluidStorageProxy(int slot) {
            super(Integer.MAX_VALUE);
            this.slot = slot;
        }

        @Override
        public FluidStack getFluid() {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? FluidStack.empty() : config.getCatalystFluids()[slot].getFluid();
        }

        @Override
        public void setFluid(FluidStack fluid) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            if (config != null) config.getCatalystFluids()[slot].setFluid(fluid);
        }

        @Override
        public long getCapacity() {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? Integer.MAX_VALUE : config.getCatalystFluids()[slot].getCapacity();
        }
    }

    private final class FluidStorageProxy extends FluidStorage {

        private final int slot;

        private FluidStorageProxy(int slot) {
            super(Integer.MAX_VALUE);
            this.slot = slot;
        }

        @Override
        public FluidStack getFluid() {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? FluidStack.empty() : config.getSpecialFluids()[slot].getFluid();
        }

        @Override
        public void setFluid(FluidStack fluid) {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            if (config != null) config.getSpecialFluids()[slot].setFluid(fluid);
        }

        @Override
        public long getCapacity() {
            GTNAPatternBufferSlotConfig config = machine.getSelectedConfig();
            return config == null ? Integer.MAX_VALUE : config.getSpecialFluids()[slot].getCapacity();
        }
    }
}

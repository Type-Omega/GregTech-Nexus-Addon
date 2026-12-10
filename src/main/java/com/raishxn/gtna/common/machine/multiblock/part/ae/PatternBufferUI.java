package com.raishxn.gtna.common.machine.multiblock.part.ae;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.integration.ae2.gui.widget.AETextInputButtonWidget;
import com.gregtechceu.gtceu.integration.ae2.gui.widget.slot.AEPatternViewSlotWidget;

import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import appeng.crafting.pattern.EncodedPatternItem;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Pattern Buffer main UI matching GTLAdditions' {@code MESuperPatternBufferPartMachine} +
 * {@code PaginationUIManager} 1:1: a compact 9x6 paginated pattern grid with a draggable
 * {@link PatternBufferSlotPopup} docked beside it on middle-click.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
final class PatternBufferUI {

    private final GTNAMEPatternBufferPartMachine machine;
    private final List<WidgetGroup> patternPages = new ArrayList<>();
    private PatternBufferSlotPopup slotPopup;

    PatternBufferUI(GTNAMEPatternBufferPartMachine machine) {
        this.machine = machine;
    }

    WidgetGroup createUIWidget() {
        int pageHeight = PatternBufferLayout.pageHeightFor(machine.getMaxPatternCount());
        WidgetGroup group = new WidgetGroup(0, 0, PatternBufferLayout.PAGE_WIDTH, pageHeight) {

            @Override
            public void detectAndSendChanges() {
                refreshPageVisibility();
                super.detectAndSendChanges();
            }

            @Override
            public void updateScreen() {
                refreshPageVisibility();
                super.updateScreen();
            }
        };
        group.setBackground(GuiTextures.BACKGROUND);

        group.addWidget(new LabelWidget(PatternBufferLayout.PATTERN_GRID_X,
                PatternBufferLayout.PATTERN_HEADER_Y,
                () -> machine.isOnlineForUi() ? "gtceu.gui.me_network.online" : "gtceu.gui.me_network.offline"));
        group.addWidget(new AETextInputButtonWidget(PatternBufferLayout.RENAME_FIELD_X,
                PatternBufferLayout.RENAME_FIELD_Y, PatternBufferLayout.RENAME_FIELD_WIDTH,
                PatternBufferLayout.RENAME_FIELD_HEIGHT)
                .setText(machine.getCustomName())
                .setOnConfirm(machine::setCustomName)
                .setButtonTooltips(Component.translatable("gui.gtceu.rename.desc")));

        slotPopup = new PatternBufferSlotPopup(machine, () -> selectSlot(-1));
        group.waitToAdded(slotPopup);

        int pageCount = getPageCount();
        machine.setCurrentPage(Math.max(0, Math.min(machine.getCurrentPage(), pageCount - 1)));
        for (int page = 0; page < pageCount; page++) {
            WidgetGroup pageGroup = new WidgetGroup(0, 0, PatternBufferLayout.PAGE_WIDTH, pageHeight);
            patternPages.add(pageGroup);
            group.addWidget(pageGroup);
            addPatternPage(pageGroup, page);
        }
        refreshPageVisibility();

        int navY = PatternBufferLayout.navRowY(PatternBufferLayout.rowsFor(machine.getMaxPatternCount()));
        group.addWidget(new ButtonWidget(PatternBufferLayout.NAV_LEFT_X, navY,
                PatternBufferLayout.NAV_BUTTON_WIDTH, PatternBufferLayout.NAV_BUTTON_HEIGHT,
                new GuiTextureGroup(GuiTextures.BUTTON, new TextTexture("<<")), clickData -> {
                    if (!clickData.isRemote && machine.getCurrentPage() > 0) {
                        machine.setCurrentPage(machine.getCurrentPage() - 1);
                        refreshPageVisibility();
                    }
                }).setHoverTooltips(Component.translatable("gtna.machine.pattern_buffer.previous_page")));
        group.addWidget(new LabelWidget((PatternBufferLayout.PAGE_WIDTH - 12) / 2, navY + 2,
                () -> (machine.getCurrentPage() + 1) + " / " + getPageCount()));
        group.addWidget(new ButtonWidget(PatternBufferLayout.NAV_RIGHT_X, navY,
                PatternBufferLayout.NAV_BUTTON_WIDTH, PatternBufferLayout.NAV_BUTTON_HEIGHT,
                new GuiTextureGroup(GuiTextures.BUTTON, new TextTexture(">>")), clickData -> {
                    if (!clickData.isRemote && machine.getCurrentPage() + 1 < getPageCount()) {
                        machine.setCurrentPage(machine.getCurrentPage() + 1);
                        refreshPageVisibility();
                    }
                }).setHoverTooltips(Component.translatable("gtna.machine.pattern_buffer.next_page")));

        slotPopup.applySelectionState(machine.getSelectedSlot() >= 0);
        slotPopup.refreshSelectedConfigPreview();
        return group;
    }

    private void addPatternPage(WidgetGroup pageGroup, int page) {
        int firstSlot = page * PatternBufferLayout.PATTERNS_PER_PAGE;
        int maxPatternCount = machine.getMaxPatternCount();
        int rows = PatternBufferLayout.rowsFor(maxPatternCount - firstSlot);
        int index = firstSlot;
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < PatternBufferLayout.PATTERN_COLUMNS && index < maxPatternCount &&
                    index < firstSlot + PatternBufferLayout.PATTERNS_PER_PAGE; x++) {
                int finalIndex = index;
                PatternSlotWidget slotWidget = new PatternSlotWidget(machine.getPatternInventory(), index++,
                        PatternBufferLayout.PATTERN_GRID_X + x * PatternBufferLayout.PATTERN_CELL,
                        PatternBufferLayout.PATTERN_GRID_Y + y * PatternBufferLayout.PATTERN_CELL, finalIndex);
                slotWidget.setOccupiedTexture(GuiTextures.SLOT);
                slotWidget.setItemHook(stack -> {
                    if (!stack.isEmpty() && stack.getItem() instanceof EncodedPatternItem encodedPatternItem) {
                        ItemStack output = encodedPatternItem.getOutput(stack);
                        if (!output.isEmpty()) return output;
                    }
                    return stack;
                });
                slotWidget.setChangeListener(() -> machine.onPatternChange(finalIndex));
                slotWidget.setBackground(GuiTextures.SLOT, GuiTextures.PATTERN_OVERLAY);
                slotWidget.setOnAddedTooltips((widget, tooltips) -> {
                    tooltips.add(Component.translatable("gtna.machine.pattern_buffer.middle_click_hint"));
                    GTNAPatternBufferSlotConfig[] slotConfigs = machine.getSlotConfigs();
                    if (finalIndex >= 0 && finalIndex < slotConfigs.length && slotConfigs[finalIndex].isCacheRecipe()) {
                        tooltips.add(Component.translatable("gtna.machine.pattern_buffer.recipe_cached"));
                    }
                });
                pageGroup.addWidget(slotWidget);
            }
        }
    }

    private void refreshPageVisibility() {
        for (int page = 0; page < patternPages.size(); page++) {
            boolean visible = page == machine.getCurrentPage();
            patternPages.get(page).setVisible(visible);
            patternPages.get(page).setActive(visible);
        }
    }

    private int getPageCount() {
        return Math.max(1, (int) Math.ceil(machine.getMaxPatternCount() /
                (double) PatternBufferLayout.PATTERNS_PER_PAGE));
    }

    private void selectSlot(int slot) {
        int previous = machine.getSelectedSlot();
        if (slot >= 0 && slot < machine.getMaxPatternCount() && previous == slot) {
            machine.setSelectedSlot(-1);
        } else {
            machine.setSelectedSlot(slot >= 0 && slot < machine.getMaxPatternCount() ? slot : -1);
        }
        if (slotPopup != null) {
            slotPopup.applySelectionState(machine.getSelectedSlot() >= 0);
            slotPopup.refreshSelectedConfigPreview();
        }
    }

    void refreshSelectedConfigPreview() {
        if (slotPopup != null) {
            slotPopup.refreshSelectedConfigPreview();
        }
    }

    private final class PatternSlotWidget extends AEPatternViewSlotWidget {

        private final int logicalSlot;

        private PatternSlotWidget(CustomItemStackHandler itemHandler, int slotIndex, int xPosition, int yPosition,
                                  int logicalSlot) {
            super(itemHandler, slotIndex, xPosition, yPosition);
            this.logicalSlot = logicalSlot;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (isMouseOverElement(mouseX, mouseY) && button == 2) {
                selectSlot(logicalSlot);
                writeClientAction(200, buffer -> buffer.writeVarInt(logicalSlot));
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public void handleClientAction(int id, FriendlyByteBuf buffer) {
            super.handleClientAction(id, buffer);
            if (id == 200) {
                selectSlot(buffer.readVarInt());
            }
        }
    }
}

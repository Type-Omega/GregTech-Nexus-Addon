package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.GhostCircuitSlotWidget;
import com.gregtechceu.gtceu.common.machine.multiblock.part.SteamItemBusPartMachine;
import com.gregtechceu.gtceu.config.ConfigHolder;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.utils.Position;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SteamItemBusPartMachine.class, remap = false)
public class SteamItemBusCircuitMixin {

    // EN: GTCEu provides a circuit inventory for steam inputs, but its steam screen omits the configurator.
    // PT: O GTCEu fornece um inventário de circuito para entradas a vapor, mas a tela omite o configurador.
    // ZH: GTCEu 蒸汽输入总线有电路槽，但蒸汽界面缺少配置控件。
    @Inject(method = "createUI", at = @At("RETURN"))
    private void gtna$addGhostCircuit(Player player, CallbackInfoReturnable<ModularUI> cir) {
        var bus = (SteamItemBusPartMachine) (Object) this;
        if (!ConfigHolder.INSTANCE.machines.ghostCircuit || !bus.isCircuitSlotEnabled()) {
            return;
        }
        var widget = new GhostCircuitSlotWidget();
        widget.setCircuitInventory(bus.getCircuitInventory().storage);
        widget.setCanPutItems(false);
        widget.setCanTakeItems(false);
        widget.setBackground(GuiTextures.SLOT, GuiTextures.INT_CIRCUIT_OVERLAY);
        widget.setHoverTooltips(Component.translatable("gtceu.gui.circuit.title"));
        int rows = (int) Math.sqrt(bus.getInventory().getSlots());
        widget.setSelfPosition(new Position(151, 18 + 18 * rows));
        cir.getReturnValue().widget(widget);
    }
}

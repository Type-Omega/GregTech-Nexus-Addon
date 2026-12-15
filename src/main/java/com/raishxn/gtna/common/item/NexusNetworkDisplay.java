package com.raishxn.gtna.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import com.raishxn.gtna.common.data.NexusEnergyNetwork;
import com.typeomega.lib.data.Int128;
import com.typeomega.lib.ui.NumberText;

import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;

/** Shared exact network balance and explicit unlimited capacity presentation. */
public final class NexusNetworkDisplay {

    private NexusNetworkDisplay() {}

    // EN: every Nexus screen goes through the Lib's NumberText, so EU reads the same everywhere (SI prefixes, then
    // scientific past yotta).
    // PT: toda tela do Nexus passa pelo NumberText da Lib, então EU aparece igual em todo lugar (prefixos SI, depois
    // notação científica além de yotta).
    // ZH: 所有 Nexus 界面都使用 Lib 的 NumberText，EU 在各处显示一致（SI 前缀，超过 yotta 后用科学计数法）。
    public static String formatEnergy(BigInteger energy) {
        return NumberText.compact(energy);
    }

    public static String compact(Int128 value) {
        return NumberText.compact(value.toBigInteger());
    }

    public static Component machineName(String name) {
        return name.startsWith("block.") ? Component.translatable(name) : Component.literal(name);
    }

    public static Component capacity(boolean unlimited, Int128 capacity) {
        return Component.translatable("gtna.nexus.capacity", unlimited ? "∞" : compact(capacity));
    }

    public static Component transfer(boolean unlimited, Int128 transfer) {
        return Component.translatable("gtna.nexus.transfer", unlimited ? "∞" : compact(transfer));
    }

    public static Component energy(NexusEnergyNetwork network, UUID owner) {
        var amount = network.getExactEnergy(owner);
        return Component.translatable("gtna.nexus.energy", formatEnergy(amount),
                network.isUnlimited(owner) ? "∞" : compact(network.getMaxCapacity(owner)))
                .withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.literal(NumberFormat.getIntegerInstance(Locale.US).format(amount) + " EU"))));
    }
}

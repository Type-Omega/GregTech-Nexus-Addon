package com.raishxn.gtna.data.lang;

import com.raishxn.gtna.data.GTNALangProvider;

/** English text of the Quantum Network Terminal and Nexus Flux Matrix screens ({@code gtna.nexus.ui.*}). */
public final class NexusUiLang {

    private NexusUiLang() {}

    public static void add(GTNALangProvider provider) {
        provider.add("gtna.nexus.ui.title_terminal", "§b§l⚡ Quantum Network Terminal");
        provider.add("gtna.nexus.ui.title_matrix", "§b§lNexus Flux Matrix");
        provider.add("gtna.nexus.ui.network", "§7Network: §f%s");
        provider.add("gtna.nexus.ui.status_online", "§7Status: §a✅ ONLINE");
        provider.add("gtna.nexus.ui.matrix_formed", "§7Matrix: §a✅ FORMED");
        provider.add("gtna.nexus.ui.matrix_not_formed", "§7Matrix: §c✖ NOT FORMED");
        provider.add("gtna.nexus.ui.stats", "§6§l⚙ Matrix Stats");
        provider.add("gtna.nexus.ui.capacitors", "§7Capacitors: §a%s");
        provider.add("gtna.nexus.ui.average_tier", "§7Average Tier: §e%s §7(Tier %s)");
        provider.add("gtna.nexus.ui.efficiency", "§7Efficiency: §d%s%%");
        provider.add("gtna.nexus.ui.cross_dim_on", "§7Cross-Dim: §a✅ Enabled");
        provider.add("gtna.nexus.ui.cross_dim_off", "§7Cross-Dim: §c✖ Disabled");
        provider.add("gtna.nexus.ui.energy", "§b§l🔋 Energy");
        provider.add("gtna.nexus.ui.gross_input", "§7⬆ Gross Input: +%s EU/t");
        provider.add("gtna.nexus.ui.credited_input", "§a⬆ Credited Input: +%s EU/t");
        provider.add("gtna.nexus.ui.loss", "§c⬇ Effective Loss: -%s EU/t");
        provider.add("gtna.nexus.ui.output", "§c⬇ Avg Output: -%s EU/t");
        provider.add("gtna.nexus.ui.time_to_empty", "§7⏱ Time to Empty: §f%s");
        provider.add("gtna.nexus.ui.time_empty", "§c0s (EMPTY)");
        provider.add("gtna.nexus.ui.time_charging", "§a∞ (Charging)");
        provider.add("gtna.nexus.ui.connections", "§e§l📋 Connections (%s):");
        provider.add("gtna.nexus.ui.click_to_locate", "§7Click a connection to locate it");
        provider.add("gtna.nexus.ui.connection_hover", "§ePos: %s\n§7Dim: %s\n§bClick to locate");
        provider.add("gtna.nexus.ui.no_connections", "§8  No active connections.");
        provider.add("gtna.nexus.ui.locate", " §b[Locate]");
    }
}

package com.raishxn.gtna.mixin.ae2;

import appeng.api.networking.crafting.*;
import appeng.api.stacks.AEKey;
import appeng.crafting.CraftingCalculation;
import appeng.crafting.inv.NetworkCraftingSimulationState;
import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.ae2plan.GraphPlan;
import com.raishxn.gtna.config.GTNABalance;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftingCalculation.class, remap = false)
public abstract class CraftingCalculationMixin {

    @Shadow
    @Final
    private NetworkCraftingSimulationState networkInv;
    @Shadow
    @Final
    private AEKey output;
    @Shadow
    @Final
    private long requestedAmount;
    @Shadow
    @Final
    private CalculationStrategy strategy;
    @Shadow
    @Final
    ICraftingSimulationRequester simRequester;

    // EN: Keep AE2's run/finish handshake even when replacing computePlan.
    // PT: Preserva o protocolo run/finish do AE2 ao substituir computePlan.
    // ZH: 替换 computePlan 时保留 AE2 的 run/finish 同步。
    @Inject(method = "computePlan", at = @At("HEAD"), cancellable = true)
    private void gtna$plan(CallbackInfoReturnable<ICraftingPlan> cir) {
        if (strategy != CalculationStrategy.REPORT_MISSING_ITEMS) return;
        try {
            GraphPlan.Probe probe = simRequester instanceof GraphPlan.Probe p ? p : null;
            if (!(probe == null ? GTNABalance.getMachines().ae2GraphPlanner : probe.enabled())) return;
            var node = simRequester.getGridNode();
            if (node == null) return;
            var result = GraphPlan.calculate(node.getGrid().getCraftingService(), networkInv, output, requestedAmount);
            if (result != null) {
                if (probe != null) probe.planned();
                cir.setReturnValue(result);
            }
        } catch (RuntimeException e) {
            GTNACORE.LOGGER.warn("AE2 graph planning failed, retrying with AE2", e);
        }
    }
}

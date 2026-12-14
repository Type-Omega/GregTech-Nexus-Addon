package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import com.raishxn.gtna.api.machine.multiblock.GTNAPartAbility;
import com.raishxn.gtna.config.GTNABalance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EN: Every multiblock slot that accepts a Maintenance or Parallel Hatch also accepts one Thread Hatch.
 * PT: Todo lugar de multibloco que aceita Maintenance ou Parallel Hatch também aceita um Thread Hatch.
 * ZH: 所有接受维护仓或并行仓的多方块位置也接受一个线程仓。
 */
@Mixin(value = Predicates.class, remap = false)
public abstract class ThreadHatchAbilityMixin {

    @Inject(method = "autoAbilities(ZZZ)Lcom/gregtechceu/gtceu/api/pattern/TraceabilityPredicate;",
            at = @At("RETURN"),
            cancellable = true)
    private static void gtna$acceptThreadHatch(boolean checkMaintenance, boolean checkMuffler, boolean checkParallel,
                                               CallbackInfoReturnable<TraceabilityPredicate> cir) {
        if (!(checkMaintenance || checkParallel) || !GTNABalance.threadsOnAnyMultiblock()) return;
        // EN: read the hatch blocks when the pattern is checked, not when it is built: GTCEu can build its patterns
        // before GTNA has registered the Thread Hatch, and Predicates.abilities copies the block list at once.
        // PT: lê os blocos do hatch na checagem do padrão, não na montagem: o GTCEu pode montar seus padrões antes de
        // o GTNA registrar o Thread Hatch, e Predicates.abilities copia a lista de blocos na hora.
        // ZH: 在检查结构时（而非构建时）读取线程仓方块：GTCEu 可能在 GTNA 注册线程仓之前就构建结构，
        // 而 Predicates.abilities 会立即复制方块列表。
        TraceabilityPredicate threadHatch = new TraceabilityPredicate(
                state -> GTNAPartAbility.THREAD_HATCH.getAllBlocks().contains(state.getBlockState().getBlock()),
                () -> GTNAPartAbility.THREAD_HATCH.getAllBlocks().stream().map(BlockInfo::fromBlock)
                        .toArray(BlockInfo[]::new));
        cir.setReturnValue(cir.getReturnValue().or(threadHatch.setMaxGlobalLimited(1)));
    }
}

package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;

import com.raishxn.gtna.common.machine.trait.GTNAMultipleRecipesLogic;
import com.raishxn.gtna.config.GTNABalance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EN: Electric multiblocks that keep GTCEu's plain {@code RecipeLogic} get GTNA's thread logic instead, which runs
 * EN: GTCEu's own logic while no Thread Hatch adds threads. Machines with their own logic (assembly line, distillation
 * EN: tower, cleanroom ...) keep it.
 * PT: Multiblocos elétricos que usam a {@code RecipeLogic} comum do GTCEu passam a usar a lógica de threads do GTNA,
 * PT: que roda a lógica do próprio GTCEu enquanto nenhum Thread Hatch dá threads. Máquinas com lógica própria (linha
 * PT: de montagem, torre de destilação, sala limpa ...) ficam com a delas.
 * ZH: 使用 GTCEu 普通 {@code RecipeLogic} 的电力多方块改用 GTNA 的线程逻辑；在没有线程仓增加线程时，它仍运行
 * ZH: GTCEu 自己的逻辑。拥有自定义逻辑的机器（装配线、蒸馏塔、超净间等）保持不变。
 */
@Mixin(value = WorkableMultiblockMachine.class, remap = false)
public abstract class ThreadAnyMultiblockMixin {

    @Inject(method = "createRecipeLogic", at = @At("RETURN"), cancellable = true)
    private void gtna$threadedLogic(Object[] args, CallbackInfoReturnable<RecipeLogic> cir) {
        RecipeLogic original = cir.getReturnValue();
        if (original == null || original.getClass() != RecipeLogic.class) return;
        if (!((Object) this instanceof WorkableElectricMultiblockMachine machine)) return;
        if (!GTNABalance.threadsOnAnyMultiblock()) return;
        cir.setReturnValue(new GTNAMultipleRecipesLogic(machine, true));
    }
}

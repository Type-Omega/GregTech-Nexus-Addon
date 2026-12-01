package com.raishxn.gtna.mixin.pipez;

import com.raishxn.gtna.integration.pipez.PipezIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * EN: GTOCore (LGPLv3): item pipes move items every 20 ticks whatever the upgrade; upgrades still raise the amount.
 * PT: GTOCore (LGPLv3): canos de item movem a cada 20 ticks com qualquer upgrade; o upgrade ainda aumenta a quantidade.
 * ZH: GTOCore（LGPLv3）：物品管道无论升级如何都每 20 tick 传输一次；升级仍提高数量。
 */
@Pseudo
@Mixin(targets = "de.maxhenkel.pipez.blocks.tileentity.types.ItemPipeType", remap = false)
public class PipezItemPipeTypeMixin {

    @Inject(method = "getSpeed", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtna$fixedSpeed(CallbackInfoReturnable<Integer> cir) {
        if (PipezIntegration.active()) cir.setReturnValue(20);
    }
}

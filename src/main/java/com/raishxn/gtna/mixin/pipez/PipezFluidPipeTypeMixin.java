package com.raishxn.gtna.mixin.pipez;

import net.minecraftforge.server.ServerLifecycleHooks;

import com.raishxn.gtna.integration.pipez.PipezIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EN: GTOCore (LGPLv3): fluid pipes transfer once per second instead of every tick, to save server time.
 * PT: GTOCore (LGPLv3): canos de fluido transferem uma vez por segundo em vez de todo tick, para poupar o servidor.
 * ZH: GTOCore（LGPLv3）：流体管道每秒传输一次而非每 tick，以节省服务器性能。
 */
@Pseudo
@Mixin(targets = "de.maxhenkel.pipez.blocks.tileentity.types.FluidPipeType", remap = false)
public class PipezFluidPipeTypeMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtna$oncePerSecond(CallbackInfo ci) {
        if (!PipezIntegration.active()) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.getTickCount() % 20 != 10) ci.cancel();
    }
}

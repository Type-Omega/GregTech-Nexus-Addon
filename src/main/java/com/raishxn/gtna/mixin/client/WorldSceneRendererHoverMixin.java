package com.raishxn.gtna.mixin.client;

import com.lowdragmc.lowdraglib.client.scene.ISceneBlockRenderHook;
import com.lowdragmc.lowdraglib.client.scene.WorldSceneRenderer;
import com.lowdragmc.lowdraglib.utils.PositionedRect;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * EN: {@code WorldSceneRenderer#render} calls {@code unProject(mouseX, mouseY)} every single frame, issuing a
 * EN: synchronous {@code glReadPixels(GL_DEPTH_COMPONENT)} GPU stall even when the cursor is outside the scene or
 * EN: neither the mouse nor the camera moved. Cache the last unprojected hit while scene, camera and mouse stay fixed.
 * PT: {@code WorldSceneRenderer#render} chama {@code unProject(mouseX, mouseY)} em todo quadro, causando um stall
 * PT: síncrono de {@code glReadPixels} na GPU mesmo com o mouse parado ou fora da cena. Cacheia o último resultado
 * PT: enquanto cena, câmera e mouse não mudarem.
 * ZH: {@code WorldSceneRenderer#render} 每帧都会调用 {@code unProject(mouseX, mouseY)}，即使鼠标未移动或不在场景内也会触发
 * ZH: 同步 {@code glReadPixels} GPU 停顿。此处在场景、相机和鼠标不变时缓存上一次结果。
 */
@Mixin(value = WorldSceneRenderer.class, remap = false)
public abstract class WorldSceneRendererHoverMixin {

    @Shadow
    protected boolean useCache;
    @Shadow
    @SuppressWarnings("rawtypes")
    protected AtomicReference cacheState;
    @Shadow
    private Consumer<BlockHitResult> onLookingAt;
    @Shadow
    private Vector3f eyePos;
    @Shadow
    private Vector3f lookAt;
    @Shadow
    private Vector3f lastHit;

    @Shadow
    public abstract Vector3f unProject(int mouseX, int mouseY);

    @Shadow
    protected abstract PositionedRect getPositionedRect(int x, int y, int width, int height);

    @Unique
    private int gtna$lastMouseX = Integer.MIN_VALUE;
    @Unique
    private int gtna$lastMouseY = Integer.MIN_VALUE;
    @Unique
    private float gtna$lastEyeX, gtna$lastEyeY, gtna$lastEyeZ;
    @Unique
    private float gtna$lastLookX, gtna$lastLookY, gtna$lastLookZ;
    @Unique
    private Vector3f gtna$cachedHit;
    @Unique
    private boolean gtna$hasCachedHit;

    @Redirect(method = "render",
              at = @At(value = "INVOKE",
                       target = "Lcom/lowdragmc/lowdraglib/client/scene/WorldSceneRenderer;unProject(II)Lorg/joml/Vector3f;"),
              require = 1)
    private Vector3f gtna$cachedUnProject(WorldSceneRenderer self, int mouseX, int mouseY,
                                          com.mojang.blaze3d.vertex.PoseStack poseStack, float x, float y, float width,
                                          float height, int argMouseX, int argMouseY) {
        if (onLookingAt == null) {
            return lastHit != null ? lastHit : new Vector3f();
        }
        PositionedRect rect = getPositionedRect((int) x, (int) y, (int) width, (int) height);
        boolean inside = mouseX > rect.position.x && mouseX < rect.position.x + rect.size.width &&
                mouseY > rect.position.y && mouseY < rect.position.y + rect.size.height;
        if (!inside) {
            return lastHit != null ? lastHit : new Vector3f();
        }
        boolean compiled = !useCache || "COMPILED".equals(String.valueOf(cacheState.get()));
        boolean sameInputs = gtna$hasCachedHit && compiled &&
                mouseX == gtna$lastMouseX && mouseY == gtna$lastMouseY &&
                eyePos.x == gtna$lastEyeX && eyePos.y == gtna$lastEyeY && eyePos.z == gtna$lastEyeZ &&
                lookAt.x == gtna$lastLookX && lookAt.y == gtna$lastLookY && lookAt.z == gtna$lastLookZ;
        if (sameInputs) {
            return new Vector3f(gtna$cachedHit);
        }
        Vector3f hit = unProject(mouseX, mouseY);
        gtna$lastMouseX = mouseX;
        gtna$lastMouseY = mouseY;
        gtna$lastEyeX = eyePos.x;
        gtna$lastEyeY = eyePos.y;
        gtna$lastEyeZ = eyePos.z;
        gtna$lastLookX = lookAt.x;
        gtna$lastLookY = lookAt.y;
        gtna$lastLookZ = lookAt.z;
        gtna$cachedHit = new Vector3f(hit);
        gtna$hasCachedHit = compiled;
        return hit;
    }

    @Inject(method = { "deleteCacheBuffer", "needCompileCache" }, at = @At("HEAD"))
    private void gtna$invalidateHoverCache(CallbackInfoReturnable<WorldSceneRenderer> cir) {
        gtna$hasCachedHit = false;
    }

    @Inject(method = "addRenderedBlocks", at = @At("HEAD"))
    private void gtna$invalidateHoverOnBlocks(Collection<BlockPos> blocks, ISceneBlockRenderHook hook,
                                              CallbackInfoReturnable<WorldSceneRenderer> cir) {
        gtna$hasCachedHit = false;
    }

    @Inject(method = "setBlocked", at = @At("HEAD"))
    private void gtna$invalidateHoverOnBlocked(java.util.Set<BlockPos> blocked,
                                               CallbackInfoReturnable<WorldSceneRenderer> cir) {
        gtna$hasCachedHit = false;
    }

    @Inject(method = "setCameraLookAt", at = @At("HEAD"), require = 0)
    private void gtna$invalidateHoverOnCam(CallbackInfo ci) {
        gtna$hasCachedHit = false;
    }
}

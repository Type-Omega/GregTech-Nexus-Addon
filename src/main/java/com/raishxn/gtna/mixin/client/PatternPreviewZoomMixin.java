package com.raishxn.gtna.mixin.client;

import com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget;

import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;

import net.minecraft.core.BlockPos;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EN: LDLib places the preview camera 3.5 × √(longest side) blocks from the centre, which is inside any structure
 * EN: longer than ~12 blocks: a 45-block megastructure opened inside its own walls (dark, or black with some drivers).
 * EN: After each scene setup the camera is moved back to at least 1.2 × the longest side.
 * PT: A LDLib põe a câmera da prévia a 3,5 × √(maior lado) blocos do centro, o que fica dentro de qualquer estrutura
 * PT: com mais de ~12 blocos: uma megaestrutura de 45 blocos abria dentro das próprias paredes (escura, ou preta em
 * PT: alguns drivers). Depois de montar cada cena a câmera recua para pelo menos 1,2 × o maior lado.
 * ZH: LDLib 将预览相机放在距中心 3.5 × √(最长边) 格处，对超过约 12 格的结构会落在结构内部：45 格的巨构会在自身墙内
 * ZH: 打开（画面昏暗，部分驱动下全黑）。每次搭建场景后，将相机后移至至少 1.2 × 最长边。
 */
@Mixin(value = PatternPreviewWidget.class, remap = false)
public abstract class PatternPreviewZoomMixin {

    @Shadow
    @Final
    private SceneWidget sceneWidget;

    @Inject(method = "setupScene", at = @At("TAIL"))
    private void gtna$fitCamera(CallbackInfo ci) {
        var core = sceneWidget.getCore();
        if (core == null || core.isEmpty()) return;
        int minX = Integer.MAX_VALUE, minY = minX, minZ = minX, maxX = Integer.MIN_VALUE, maxY = maxX, maxZ = maxX;
        for (BlockPos p : core) {
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
            minZ = Math.min(minZ, p.getZ());
            maxX = Math.max(maxX, p.getX());
            maxY = Math.max(maxY, p.getY());
            maxZ = Math.max(maxZ, p.getZ());
        }
        int longest = Math.max(maxX - minX, Math.max(maxY - minY, maxZ - minZ)) + 1;
        float fit = Math.min(999f, longest * 1.2f);
        if (sceneWidget.getZoom() < fit) sceneWidget.setZoom(fit);
    }
}

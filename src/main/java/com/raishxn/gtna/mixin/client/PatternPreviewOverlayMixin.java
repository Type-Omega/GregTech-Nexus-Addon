package com.raishxn.gtna.mixin.client;

import com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget;

import com.lowdragmc.lowdraglib.client.scene.WorldSceneRenderer;
import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;
import com.lowdragmc.lowdraglib.utils.BlockPosFace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.vertex.PoseStack;
import com.typeomega.lib.preview.PreviewRaycaster;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Set;

/**
 * EN: {@code PatternPreviewWidget$1#renderBlockOverLay} falls back to scanning every single {@code BlockPos} in
 * EN: {@code core} (up to 171k blocks) whenever the cursor hovers empty space around a sparse megastructure.
 * EN: This replaces that O(N) loop with {@link PreviewRaycaster#trace} using a cached bounding box.
 * PT: {@code PatternPreviewWidget$1#renderBlockOverLay} varre todos os {@code BlockPos} de {@code core} (até 171 mil
 * PT: blocos) sempre que o cursor passa pelo espaço vazio ao redor de uma mega. Isto troca o loop O(N) por
 * PT: {@link PreviewRaycaster#trace} com AABB cacheada.
 * ZH: 当鼠标悬停在稀疏巨型结构周围的空白区域时，{@code PatternPreviewWidget$1#renderBlockOverLay} 会遍历 {@code core}
 * ZH: 中的每一个方块（最多 17.1 万个）。此处将其替换为带包围盒缓存的 {@link PreviewRaycaster#trace}。
 */
@Mixin(targets = "com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget$1", remap = false)
public abstract class PatternPreviewOverlayMixin extends SceneWidget {

    @Unique
    private Set<BlockPos> gtna$cachedCoreRef;
    @Unique
    private int gtna$cachedCoreSize = -1;
    @Unique
    private AABB gtna$cachedBounds;

    protected PatternPreviewOverlayMixin(int x, int y, int width, int height, Level world) {
        super(x, y, width, height, world);
    }

    @Inject(method = "renderBlockOverLay", at = @At("HEAD"), cancellable = true)
    private void gtna$sparseRayOverlay(WorldSceneRenderer renderer, CallbackInfo ci) {
        ci.cancel();
        PoseStack poseStack = new PoseStack();
        this.hoverPosFace = null;
        this.hoverItem = null;
        if (this.isMouseOverElement(this.currentMouseX, this.currentMouseY)) {
            BlockHitResult hit = renderer.getLastTraceResult();
            if (hit != null && this.core != null) {
                if (this.core.contains(hit.getBlockPos())) {
                    this.hoverPosFace = new BlockPosFace(hit.getBlockPos(), hit.getDirection());
                } else if (!this.useOrtho) {
                    Vector3f hitPos = hit.getLocation().toVector3f();
                    Level world = renderer.world;
                    Vec3 eyePos = new Vec3(renderer.getEyePos());
                    hitPos.mul(2.0f);
                    Vec3 endPos = new Vec3(hitPos.x - eyePos.x, hitPos.y - eyePos.y, hitPos.z - eyePos.z);
                    AABB bounds = gtna$boundsOf(this.core);
                    BlockHitResult rayHit = PreviewRaycaster.trace(world, this.core, bounds, eyePos, endPos);
                    if (rayHit != null) {
                        this.hoverPosFace = new BlockPosFace(rayHit.getBlockPos(), rayHit.getDirection());
                    }
                }
            }
        }

        if (this.hoverPosFace != null) {
            BlockState state = this.getDummyWorld().getBlockState(this.hoverPosFace.pos);
            this.hoverItem = state.getBlock().getCloneItemStack(this.getDummyWorld(), this.hoverPosFace.pos, state);
        }

        BlockPosFace tmp = this.dragging ? this.clickPosFace : this.hoverPosFace;
        if (this.selectedPosFace != null || tmp != null) {
            if (this.selectedPosFace != null && this.renderFacing) {
                this.drawFacingBorder(poseStack, this.selectedPosFace, 0xFF00FF00);
            }
            if (tmp != null && !tmp.equals(this.selectedPosFace) && this.renderFacing) {
                this.drawFacingBorder(poseStack, tmp, -1);
            }
        }

        if (this.selectedPosFace != null && this.renderSelect) {
            com.lowdragmc.lowdraglib.client.utils.RenderUtils.renderBlockOverLay(poseStack, this.selectedPosFace.pos,
                    0.6f, 0.0f, 0.0f, 1.03f);
        }

        if (this.afterWorldRender != null) {
            this.afterWorldRender.accept(this);
        }
    }

    @Unique
    private AABB gtna$boundsOf(Set<BlockPos> currentCore) {
        int size = currentCore.size();
        if (currentCore != gtna$cachedCoreRef || size != gtna$cachedCoreSize) {
            gtna$cachedCoreRef = currentCore;
            gtna$cachedCoreSize = size;
            gtna$cachedBounds = PreviewRaycaster.boundsOf(currentCore);
        }
        return gtna$cachedBounds;
    }

    @Override
    public SceneWidget setRenderedCore(Collection<BlockPos> blocks,
                                       com.lowdragmc.lowdraglib.client.scene.ISceneBlockRenderHook hook) {
        gtna$cachedCoreSize = -1;
        gtna$cachedBounds = null;
        return super.setRenderedCore(blocks, hook);
    }
}

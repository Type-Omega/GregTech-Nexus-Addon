package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.api.pattern.BlockPattern;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import com.typeomega.lib.data.BlockPosHashing;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * EN: Sizes {@code BlockPattern#getPreview}'s map with {@link BlockPosHashing}, skips inserting {@link BlockInfo#EMPTY}
 * EN: cells (e.g. {@code any()} spaces — 98% of sparse megastructures), and pre-fills the resulting 3D array with
 * EN: {@link BlockInfo#EMPTY}.
 * PT: Dimensiona o mapa de {@code BlockPattern#getPreview} com {@link BlockPosHashing}, evita inserir células
 * PT: {@link BlockInfo#EMPTY} (espaços {@code any()}), e preenche as lacunas da matriz 3D com {@link BlockInfo#EMPTY}.
 * ZH: 使用 {@link BlockPosHashing} 预分配 {@code BlockPattern#getPreview} 的映射，跳过 {@link BlockInfo#EMPTY} 单元，
 * ZH: 并用 {@link BlockInfo#EMPTY} 填充三维数组中的空位。
 */
@Mixin(value = BlockPattern.class, remap = false)
public abstract class BlockPatternPreviewMapMixin {

    @Shadow
    @Final
    protected int thumbLength;

    @Shadow
    @Final
    protected int palmLength;

    @ModifyVariable(method = "getPreview", at = @At("STORE"), ordinal = 0)
    private Map<?, ?> gtna$fastPreviewMap(Map<?, ?> blocks, int[] repetition) {
        if (!blocks.isEmpty()) return blocks;
        long cells = 0;
        for (int r : repetition) cells += r;
        cells *= (long) thumbLength * palmLength;
        // EN: Sized up front so a 300k-cell megastructure does not rehash ~15 times per page (a third of the EMI
        // opening
        // time). Air cells are no longer inserted and sparse megastructures fill ~2-5% of their box, so 1/16 of the
        // cells (at most 2^20) covers them without reserving the whole box.
        // PT: Dimensionado de antemão para que uma mega de 300 mil células não refaça o hash ~15 vezes por página (um
        // terço do tempo de abrir no EMI). Células de ar não entram mais e megas esparsas ocupam ~2-5% da caixa, então
        // 1/16 das células (no máximo 2^20) as cobre sem reservar a caixa inteira.
        // ZH: 预先确定大小，避免 30 万格巨型结构每页重新哈希约 15 次（占 EMI 打开时间的三分之一）。空气格不再插入，稀疏巨型结构
        // 只占包围盒的约 2-5%，因此按格数的 1/16（最多 2^20）即可容纳，无需为整个包围盒预留空间。
        int estimated = (int) Math.min(Math.max(64L, cells / 16L), 1 << 20);
        return new Object2ObjectOpenCustomHashMap<>(estimated, BlockPosHashing.STRATEGY);
    }

    @Redirect(method = "getPreview",
              at = @At(value = "INVOKE",
                       target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object gtna$skipEmptyCells(Map<Object, Object> map, Object key, Object value) {
        if (value == BlockInfo.EMPTY) return null;
        return map.put(key, value);
    }

    @Inject(method = "getPreview", at = @At("RETURN"))
    private void gtna$fillEmptyCells(int[] repetition, CallbackInfoReturnable<BlockInfo[][][]> cir) {
        BlockInfo[][][] result = cir.getReturnValue();
        if (result == null) return;
        for (BlockInfo[][] plane : result) {
            for (BlockInfo[] col : plane) {
                for (int i = 0; i < col.length; i++) {
                    if (col[i] == null) col[i] = BlockInfo.EMPTY;
                }
            }
        }
    }
}

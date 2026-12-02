package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.api.pattern.BlockPattern;

import com.typeomega.lib.data.BlockPosHashing;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Map;

/**
 * {@code BlockPattern.getPreview} (the shape every multiblock preview starts from) maps every cell of the bounding
 * box by {@code BlockPos} in a {@code HashMap}; vanilla's position hash collides heavily, so huge structures turn the
 * buckets into trees (seconds for the lance). The same map with a mixed 64-bit hash.
 * <p>
 * EN: The map is also sized up front from the pattern (repeated aisles x thumb x palm). Growing from 16 entries, a
 * 300k-cell megastructure rehashed about 15 times per page: a third of the time EMI spent opening those pages.
 * Iteration order was never defined (GTCEu used a HashMap), so the unlinked map keeps behaviour.
 * PT: O mapa também é criado no tamanho certo a partir do padrão (corredores repetidos x thumb x palm). Crescendo a
 * partir de 16 entradas, uma megaestrutura de 300 mil células refazia o hash umas 15 vezes por página: um terço do
 * tempo que o EMI levava para abrir essas páginas. A ordem de iteração nunca foi definida (o GTCEu usava HashMap),
 * então o mapa sem ligação mantém o comportamento.
 * ZH: 映射还根据结构预先确定大小（重复通道数 x thumb x palm）。从 16 个条目开始增长时，30 万格的巨型结构每页约重新哈希
 * 15 次，占 EMI 打开这些页面时间的三分之一。迭代顺序从未被定义（GTCEu 使用 HashMap），因此使用非链接映射不改变行为。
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
        return new Object2ObjectOpenCustomHashMap<>((int) Math.min(cells, 1 << 26), BlockPosHashing.STRATEGY);
    }
}

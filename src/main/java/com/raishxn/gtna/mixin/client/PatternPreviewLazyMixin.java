package com.raishxn.gtna.mixin.client;

import com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;

import com.lowdragmc.lowdraglib.utils.ItemStackKey;
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;

import net.minecraft.core.BlockPos;

import com.typeomega.lib.preview.PreviewLruCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * EN: Bounds {@code PatternPreviewWidget.CACHE} to an LRU of 12 multiblocks that evicts old dummy-world blocks from
 * EN: {@code LEVEL}, and materializes multi-page {@code MBPattern[]} entries lazily per page instead of building all
 * EN: 29-128 pages at once when opening EMI.
 * PT: Limita {@code PatternPreviewWidget.CACHE} a um LRU de 12 multiblocos que limpa blocos antigos de {@code LEVEL},
 * PT: e materializa páginas de {@code MBPattern[]} sob demanda em vez de montar todas as 29-128 páginas ao abrir o EMI.
 * ZH: 将 {@code PatternPreviewWidget.CACHE} 限制为 12 个多方块的 LRU 并清理 {@code LEVEL} 中的旧方块，同时按页延迟物化
 * ZH: {@code MBPattern[]}，避免打开 EMI 时一次性构建全部 29-128 页。
 */
@Mixin(value = PatternPreviewWidget.class, remap = false)
public abstract class PatternPreviewLazyMixin {

    @Unique
    private static final int GTNA$CACHE_LIMIT = 12;

    @Unique
    private static final Map<PatternPreviewWidget.MBPattern[], List<MultiblockShapeInfo>> GTNA$PENDING_SHAPES = Collections
            .synchronizedMap(new WeakHashMap<>());

    @Unique
    private static final Map<PatternPreviewWidget.MBPattern[], HashSet<ItemStackKey>> GTNA$PENDING_DROPS = Collections
            .synchronizedMap(new WeakHashMap<>());

    @Shadow
    private static TrackedDummyWorld LEVEL;

    @Shadow
    @Final
    @Mutable
    private static Map<MultiblockMachineDefinition, PatternPreviewWidget.MBPattern[]> CACHE;

    @Shadow
    @Final
    public PatternPreviewWidget.MBPattern[] patterns;

    @Shadow
    private int index;

    @Shadow
    private PatternPreviewWidget.MBPattern initializePattern(MultiblockShapeInfo shapeInfo,
                                                             HashSet<ItemStackKey> blockDrops) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void gtna$boundedLruCache(CallbackInfo ci) {
        CACHE = new PreviewLruCache<>(GTNA$CACHE_LIMIT, PatternPreviewLazyMixin::gtna$evictFromLevel);
    }

    @Unique
    private static void gtna$evictFromLevel(MultiblockMachineDefinition def,
                                            PatternPreviewWidget.MBPattern[] evicted) {
        GTNA$PENDING_SHAPES.remove(evicted);
        GTNA$PENDING_DROPS.remove(evicted);
        if (LEVEL == null || evicted == null) return;
        for (PatternPreviewWidget.MBPattern pattern : evicted) {
            if (pattern == null) continue;
            var blockMap = ((MBPatternAccessor) (Object) pattern).gtna$blockMap();
            if (blockMap == null) continue;
            for (BlockPos pos : blockMap.keySet()) {
                LEVEL.renderedBlocks.remove(pos);
                LEVEL.blockEntities.remove(pos);
            }
        }
    }

    @Inject(method = "lambda$new$2", at = @At("HEAD"), cancellable = true)
    private void gtna$lazyFirstPage(MultiblockMachineDefinition definition, HashSet<ItemStackKey> blockDrops,
                                    MultiblockMachineDefinition key,
                                    CallbackInfoReturnable<PatternPreviewWidget.MBPattern[]> cir) {
        blockDrops.add(new ItemStackKey(definition.asStack()));
        List<MultiblockShapeInfo> shapes = definition.getMatchingShapes();
        if (shapes.size() <= 1) return;

        PatternPreviewWidget.MBPattern first = initializePattern(shapes.get(0), blockDrops);
        if (first == null) {
            // Degenerate first shape: fall back to GTCEu's filter-all loop.
            return;
        }
        PatternPreviewWidget.MBPattern[] arr = new PatternPreviewWidget.MBPattern[shapes.size()];
        arr[0] = first;
        GTNA$PENDING_SHAPES.put(arr, shapes);
        GTNA$PENDING_DROPS.put(arr, blockDrops);
        cir.setReturnValue(arr);
    }

    @Inject(method = "setPage", at = @At("HEAD"))
    private void gtna$ensurePageOnSet(int page, CallbackInfo ci) {
        gtna$ensurePage(page);
    }

    @Inject(method = { "updateLayer", "onFormedSwitch", "onPosSelected" }, at = @At("HEAD"))
    private void gtna$ensureCurrentPage(CallbackInfo ci) {
        gtna$ensurePage(this.index);
    }

    @Unique
    private void gtna$ensurePage(int page) {
        if (patterns == null || page < 0 || page >= patterns.length) return;
        if (patterns[page] != null) return;
        List<MultiblockShapeInfo> shapes = GTNA$PENDING_SHAPES.get(patterns);
        if (shapes == null || page >= shapes.size()) return;
        HashSet<ItemStackKey> drops = GTNA$PENDING_DROPS.get(patterns);
        if (drops == null) drops = new HashSet<>();
        MultiblockShapeInfo shape = shapes.get(page);
        if (shape != null) {
            patterns[page] = initializePattern(shape, drops);
        }
    }
}

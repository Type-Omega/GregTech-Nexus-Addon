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

    // EN: GTCEu 7.5.3 compiles the CACHE.computeIfAbsent lambda as lambda$new$2(captured definition, key); the handler
    // must declare exactly those arguments or Mixin refuses the class when EMI opens a preview.
    // PT: O GTCEu 7.5.3 compila o lambda do CACHE.computeIfAbsent como lambda$new$2(definição capturada, chave); o
    // handler tem que declarar exatamente esses argumentos, senão o Mixin recusa a classe ao abrir a prévia no EMI.
    // ZH: GTCEu 7.5.3 将 CACHE.computeIfAbsent 的 lambda 编译为 lambda$new$2(捕获的定义, 键)；处理方法必须声明完全相同的参数，
    // 否则 EMI 打开预览时 Mixin 会拒绝该类。
    @Inject(method = "lambda$new$2", at = @At("HEAD"), cancellable = true)
    private void gtna$lazyFirstPage(MultiblockMachineDefinition definition, MultiblockMachineDefinition key,
                                    CallbackInfoReturnable<PatternPreviewWidget.MBPattern[]> cir) {
        HashSet<ItemStackKey> blockDrops = new HashSet<>();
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
        if (shapes == null || page >= shapes.size()) {
            // Evicted from the LRU while this widget is still open: keep a valid page.
            patterns[page] = patterns[0];
            return;
        }
        HashSet<ItemStackKey> drops = GTNA$PENDING_DROPS.get(patterns);
        if (drops == null) drops = new HashSet<>();
        MultiblockShapeInfo shape = shapes.get(page);
        PatternPreviewWidget.MBPattern built = shape == null ? null : initializePattern(shape, drops);
        // EN: GTCEu drops shapes without a controller (initializePattern returns null); the lazy array keeps its
        // length,
        // so such a page shows page 0 instead of leaving a null that setPage/updateLayer would dereference.
        // PT: O GTCEu descarta formas sem controlador (initializePattern devolve null); o array preguiçoso mantém o
        // tamanho, então essa página mostra a página 0 em vez de deixar um null que setPage/updateLayer acessariam.
        // ZH: GTCEu 会丢弃没有控制器的形状（initializePattern 返回 null）；惰性数组长度不变，因此该页显示第 0 页，
        // 而不是留下会被 setPage/updateLayer 解引用的 null。
        patterns[page] = built != null ? built : patterns[0];
    }
}

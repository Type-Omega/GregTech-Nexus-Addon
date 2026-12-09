package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;

import com.raishxn.gtna.api.machine.multiblock.GTNASubPatterns;
import com.typeomega.lib.preview.LazyShapeList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * EN: Builds {@code aisleRepetitions} variations and sub-patterns lazily through {@link LazyShapeList} so structures
 * EN: with dozens of pages (e.g. ME Storage's 128 pages) materialize only the opened page on demand.
 * PT: Constrói as variações de {@code aisleRepetitions} e submódulos preguiçosamente via {@link LazyShapeList}, para
 * PT: que estruturas com dezenas de páginas (ex.: 128 páginas do ME Storage) materializem só a página aberta.
 * ZH: 通过 {@link LazyShapeList} 延迟构建 {@code aisleRepetitions} 变体和子模块，使拥有数十页的结构仅在翻页时物化对应页面。
 */
@Mixin(MultiblockMachineDefinition.class)
public abstract class MultiblockMachineDefinitionMixin {

    @Shadow(remap = false)
    private Supplier<List<MultiblockShapeInfo>> shapes;

    @Shadow(remap = false)
    private Supplier<BlockPattern> patternFactory;

    // EN: Soft reference: EMI builds the shapes of all ~250 multiblocks when it reloads, and keeping them all strongly
    // made a 1.5 GB client run out of memory. The JVM now drops them under memory pressure and they are rebuilt.
    // PT: Referência fraca (soft): o EMI monta as formas dos ~250 multiblocos ao recarregar, e guardar todas de forma
    // forte fazia um cliente de 1,5 GB ficar sem memória. Agora a JVM as descarta quando falta memória e elas são
    // refeitas.
    // ZH: 软引用：EMI 重新加载时会构建约 250 个多方块的全部形状，强引用全部保留会让 1.5 GB 的客户端内存溢出。
    // 现在内存紧张时 JVM 会释放它们，需要时再重建。
    @Unique
    private volatile SoftReference<List<MultiblockShapeInfo>> gtna$shapes;

    @Inject(method = "getMatchingShapes", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtna$lazyOrCachedShapes(CallbackInfoReturnable<List<MultiblockShapeInfo>> cir) {
        var ref = gtna$shapes;
        var cached = ref == null ? null : ref.get();
        if (cached != null) {
            cir.setReturnValue(cached);
            return;
        }

        List<MultiblockShapeInfo> explicit = shapes.get();
        if (explicit != null && !explicit.isEmpty()) {
            // Let RETURN hook append sub-patterns if any.
            return;
        }

        MultiblockMachineDefinition self = (MultiblockMachineDefinition) (Object) this;
        BlockPattern pattern = patternFactory.get();
        List<int[]> reps = new ArrayList<>();
        gtna$collectRepetitions(pattern.aisleRepetitions, reps, new IntArrayList());
        List<BlockPattern> subPatterns = GTNASubPatterns.get(self);

        int mainCount = reps.size();
        int totalCount = mainCount + subPatterns.size();
        List<MultiblockShapeInfo> lazy = new LazyShapeList<>(totalCount, index -> {
            if (index < mainCount) {
                return new MultiblockShapeInfo(pattern.getPreview(reps.get(index)));
            }
            BlockPattern sub = subPatterns.get(index - mainCount);
            if (sub == null) return null;
            int[] subReps = new int[sub.aisleRepetitions.length];
            for (int i = 0; i < subReps.length; i++) {
                subReps[i] = sub.aisleRepetitions[i][0];
            }
            return new MultiblockShapeInfo(sub.getPreview(subReps));
        });

        gtna$shapes = new SoftReference<>(lazy);
        cir.setReturnValue(lazy);
    }

    @Inject(method = "getMatchingShapes", at = @At("RETURN"), cancellable = true, remap = false)
    private void gtna$appendExplicitSubPatterns(CallbackInfoReturnable<List<MultiblockShapeInfo>> cir) {
        List<MultiblockShapeInfo> current = cir.getReturnValue();
        if (current instanceof LazyShapeList<MultiblockShapeInfo>) return;

        MultiblockMachineDefinition self = (MultiblockMachineDefinition) (Object) this;
        List<BlockPattern> subPatterns = GTNASubPatterns.get(self);
        if (subPatterns.isEmpty()) {
            var shapesCopy = List.copyOf(current);
            gtna$shapes = new SoftReference<>(shapesCopy);
            cir.setReturnValue(shapesCopy);
            return;
        }

        int mainCount = current.size();
        int totalCount = mainCount + subPatterns.size();
        List<MultiblockShapeInfo> lazy = new LazyShapeList<>(totalCount, index -> {
            if (index < mainCount) return current.get(index);
            BlockPattern sub = subPatterns.get(index - mainCount);
            if (sub == null) return null;
            int[] subReps = new int[sub.aisleRepetitions.length];
            for (int i = 0; i < subReps.length; i++) {
                subReps[i] = sub.aisleRepetitions[i][0];
            }
            return new MultiblockShapeInfo(sub.getPreview(subReps));
        });
        gtna$shapes = new SoftReference<>(lazy);
        cir.setReturnValue(lazy);
    }

    @Unique
    private static void gtna$collectRepetitions(int[][] aisleRepetitions, List<int[]> out, IntArrayList stack) {
        int depth = stack.size();
        if (depth == aisleRepetitions.length) {
            out.add(stack.toIntArray());
            return;
        }
        int min = aisleRepetitions[depth][0];
        int max = aisleRepetitions[depth][1];
        for (int r = min; r <= max; r++) {
            stack.push(r);
            gtna$collectRepetitions(aisleRepetitions, out, stack);
            stack.popInt();
        }
    }
}

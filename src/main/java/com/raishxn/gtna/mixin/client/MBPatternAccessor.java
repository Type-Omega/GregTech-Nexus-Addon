package com.raishxn.gtna.mixin.client;

import com.gregtechceu.gtceu.api.gui.widget.PatternPreviewWidget;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.BlockPos;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = PatternPreviewWidget.MBPattern.class, remap = false)
public interface MBPatternAccessor {

    @Accessor("blockMap")
    Map<BlockPos, BlockInfo> gtna$blockMap();
}

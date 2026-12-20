package com.raishxn.gtna.common.item;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.item.tool.GTToolItem;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.IGTToolDefinition;
import com.gregtechceu.gtceu.api.item.tool.MaterialToolTier;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.raishxn.gtna.GTNACORE;

public class ArcLanceItem extends GTToolItem {

    public ArcLanceItem(GTToolType type, MaterialToolTier tier, Material material, IGTToolDefinition definition,
                        Properties properties) {
        super(type, tier, material, definition, properties);
    }

    public static Item registeredItem() {
        return BuiltInRegistries.ITEM.get(GTNACORE.id("echoite_vajra"));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        // EN: Older Assembler outputs skipped GT tool initialization.
        // PT: Saídas antigas do Montador pulavam a inicialização da ferramenta GT.
        // ZH: 旧版组装机的产物跳过了 GT 工具初始化。
        if (!level.isClientSide && (stack.getTag() == null || !stack.getTag().getBoolean(ToolHelper.UNBREAKABLE_KEY))) {
            var original = stack.getOrCreateTag();
            var initialized = get().getOrCreateTag();
            initialized.merge(original);
            initialized.putBoolean(ToolHelper.UNBREAKABLE_KEY, true);
            stack.setTag(initialized);
            stack.setDamageValue(0);
        }
    }
}

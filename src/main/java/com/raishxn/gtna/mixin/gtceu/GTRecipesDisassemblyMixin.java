package com.raishxn.gtna.mixin.gtceu;

import com.gregtechceu.gtceu.common.data.GTRecipes;

import net.minecraft.data.recipes.FinishedRecipe;

import com.raishxn.gtna.data.recipe.GTNADisassembly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

// EN: GTCEu adds its recipes and then every addon's, with no hook after the last one; the disassembly recipes need
// EN: all of them first (an item made by two recipes gets none), so they are written here, at the end.
// PT: O GTCEu adiciona as receitas dele e depois as de cada addon, sem gancho depois do último; as de desmontagem
// PT: precisam de todas antes (um item feito por duas receitas fica sem nenhuma), então são escritas aqui, no fim.
// ZH: GTCEu 先添加自身配方再添加各附属的配方，最后一个之后没有钩子；拆解配方需要先知道全部配方
// ZH: （由两个配方制作的物品不生成拆解），因此在这里于末尾写入。
@Mixin(value = GTRecipes.class, remap = false)
public abstract class GTRecipesDisassemblyMixin {

    @Inject(method = "recipeAddition", at = @At("RETURN"))
    private static void gtna$writeDisassembly(Consumer<FinishedRecipe> consumer, CallbackInfo ci) {
        GTNADisassembly.flush(consumer);
    }
}

package com.raishxn.gtna.data.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.common.data.GTRecipes;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNAGtoMegaRecipeTypes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Disassembly recipes (after GTO's GenerateDisassembly): every Assembler and Assembly Line recipe with one item out
 * gives back its sure inputs (items without NBT, and fluids) for the same time and EU/t. The recipes are kept while
 * the others load and written once all of them are known ({@code GTRecipesDisassemblyMixin}), so an item made by more
 * than one recipe gets none: otherwise it could be made by the cheap recipe and taken apart by the dear one.
 */
public final class GTNADisassembly {

    // EN: Never taken apart (GTO's list): components, frames and lamps come back cheaper by the material recycling,
    // EN: and taking them apart would undo the parts the player is meant to make.
    // PT: Nunca desmontados (lista do GTO): componentes, molduras e lâmpadas voltam mais baratos pela reciclagem de
    // PT: material, e desmontá-los desfaria as peças que o jogador deve fabricar.
    // ZH: 永不拆解（GTO 的列表）：组件、框架和灯通过材料回收更便宜，拆解它们会抵消玩家应当制作的零件。
    private static final String[] EXCLUDED = { "_frame", "_fence", "_electric_motor", "_electric_pump",
            "_conveyor_module", "_electric_piston", "_robot_arm", "_field_generator", "_emitter", "_sensor", "smd_",
            "_lamp", "ae2:blank_pattern" };

    private static final Map<ResourceLocation, GTRecipeBuilder> PENDING = new LinkedHashMap<>();
    private static final Set<ResourceLocation> BLOCKED = new HashSet<>();
    /** The recipe each pending disassembly came from, so a filtered-out source takes its disassembly with it. */
    private static final Map<ResourceLocation, ResourceLocation> SOURCES = new LinkedHashMap<>();
    // EN: Recipes saved through another consumer than GTCEu's own (a Forge ConditionalRecipe, which may be switched
    // EN: off by config) are not taken apart: GTCEu's consumer is the one most recipes go through.
    // PT: Receitas salvas por outro consumidor que não o do GTCEu (um ConditionalRecipe do Forge, que a config pode
    // PT: desligar) não são desmontadas: o consumidor do GTCEu é aquele pelo qual passa a maioria das receitas.
    // ZH: 通过 GTCEu 自身以外的消费者保存的配方（可被配置关闭的 Forge ConditionalRecipe）不生成拆解：
    // ZH: GTCEu 的消费者是绝大多数配方经过的那个。
    private static final Map<ResourceLocation, Consumer<FinishedRecipe>> PROVIDERS = new LinkedHashMap<>();
    private static final Map<Consumer<FinishedRecipe>, Integer> USES = new java.util.IdentityHashMap<>();

    private GTNADisassembly() {}

    /** Called for every Assembler and Assembly Line recipe as it is saved. */
    public static synchronized void record(GTRecipeBuilder recipe, Consumer<FinishedRecipe> provider) {
        var energy = recipe.EUt();
        if (energy == null || energy.isEmpty()) return;
        ItemStack made = single(recipe.output.get(ItemRecipeCapability.CAP));
        if (made == null || recipe.output.containsKey(FluidRecipeCapability.CAP)) return;
        var item = ForgeRegistries.ITEMS.getKey(made.getItem());
        if (item == null || BLOCKED.contains(item)) return;
        if (PENDING.remove(item) != null || excluded(item.toString())) {
            SOURCES.remove(item);
            PROVIDERS.remove(item);
            BLOCKED.add(item);
            return;
        }
        var back = GTNAGtoMegaRecipeTypes.DISASSEMBLY_RECIPES
                .recipeBuilder(GTNACORE.id(item.getNamespace() + "/" + item.getPath()))
                .inputItems(made).duration(recipe.duration).EUt(energy.voltage(), energy.amperage());
        boolean any = false;
        for (var content : list(recipe.input.get(ItemRecipeCapability.CAP))) {
            if (content.chance != ChanceLogic.getMaxChancedValue()) continue;
            ItemStack part = exact(content.content);
            if (part != null) {
                back.outputItems(part);
                any = true;
            }
        }
        for (var content : list(recipe.input.get(FluidRecipeCapability.CAP))) {
            if (content.chance != ChanceLogic.getMaxChancedValue() ||
                    !(content.content instanceof FluidIngredient fluid) || fluid.isEmpty())
                continue;
            back.outputFluids(fluid.copy());
            any = true;
        }
        if (any) {
            PENDING.put(item, back);
            SOURCES.put(item, recipe.id);
            PROVIDERS.put(item, provider);
            USES.merge(provider, 1, Integer::sum);
        } else BLOCKED.add(item);
    }

    /** Writes the disassembly recipes once every Assembler and Assembly Line recipe has been built. */
    public static synchronized void flush(Consumer<FinishedRecipe> provider) {
        Consumer<FinishedRecipe> main = null;
        for (var e : USES.entrySet()) if (main == null || e.getValue() > USES.get(main)) main = e.getKey();
        for (var e : PENDING.entrySet()) {
            if (PROVIDERS.get(e.getKey()) != main) continue;
            var source = SOURCES.get(e.getKey());
            if (source != null && GTRecipes.RECIPE_FILTERS.contains(source) ||
                    GTRecipes.RECIPE_FILTERS.contains(e.getValue().id))
                continue;
            e.getValue().save(provider);
        }
        PENDING.clear();
        BLOCKED.clear();
        SOURCES.clear();
        PROVIDERS.clear();
        USES.clear();
    }

    /** How many disassembly recipes are waiting (GameTests). */
    public static synchronized List<ResourceLocation> pending() {
        return new ArrayList<>(PENDING.keySet());
    }

    private static boolean excluded(String id) {
        for (String pattern : EXCLUDED) if (id.contains(pattern)) return true;
        return false;
    }

    private static List<Content> list(@Nullable List<Content> contents) {
        return contents == null ? List.of() : contents;
    }

    /** The one item stack of a recipe's outputs, or null if there is not exactly one. */
    @Nullable
    private static ItemStack single(@Nullable List<Content> outputs) {
        if (outputs == null || outputs.size() != 1) return null;
        var content = outputs.get(0);
        if (content.chance != ChanceLogic.getMaxChancedValue()) return null;
        return exact(content.content);
    }

    /** The stack an ingredient stands for when it is one item without NBT (circuits and multi-item tags excluded). */
    @Nullable
    private static ItemStack exact(Object ingredient) {
        if (!(ingredient instanceof SizedIngredient sized)) return null;
        Ingredient inner = sized.getInner();
        if (inner.getClass() != Ingredient.class) return null;
        // EN: Read the JSON, never getItems(): this runs before tags are bound, and getItems() caches the empty tag
        // EN: result inside the shared Ingredient, which left ~6,900 recipes with empty inputs on dedicated servers.
        // EN: Tag inputs were empty here anyway, so they still give no disassembly.
        // PT: Lê o JSON, nunca getItems(): isto roda antes de as tags existirem, e getItems() guarda o resultado vazio
        // PT: no Ingredient compartilhado, o que deixava ~6.900 receitas sem entrada em servidor dedicado. Entrada de
        // PT: tag já vinha vazia aqui, então continua sem desmontagem.
        // ZH: 读取 JSON，绝不调用 getItems()：此处在标签绑定之前运行，getItems() 会把空的标签结果缓存进共享的
        // ZH: Ingredient，导致专用服务器上约 6900 个配方输入为空。标签输入在这里本来就是空的，因此仍不生成拆解。
        if (!(inner.toJson() instanceof com.google.gson.JsonObject json) || !json.has("item") || json.has("tag") ||
                json.has("nbt"))
            return null;
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS
                .getValue(new net.minecraft.resources.ResourceLocation(json.get("item").getAsString()));
        if (item == null || item == net.minecraft.world.item.Items.AIR) return null;
        return new ItemStack(item, sized.getAmount());
    }
}

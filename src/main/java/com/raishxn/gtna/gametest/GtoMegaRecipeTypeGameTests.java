package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNAGtoMegaRecipeTypes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The recipe types after GTO's ideas: Disassembly, Dimensionally Transcendent Shock and the Bedrock Drilling Rig. */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class GtoMegaRecipeTypeGameTests {

    private GtoMegaRecipeTypeGameTests() {}

    private static List<GTRecipe> recipes(GameTestHelper helper, GTRecipeType type) {
        return new ArrayList<>(helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(type));
    }

    private static ResourceLocation onlyItem(GTRecipe recipe, boolean input) {
        var contents = input ? recipe.getInputContents(ItemRecipeCapability.CAP) :
                recipe.getOutputContents(ItemRecipeCapability.CAP);
        if (contents.size() != 1) return null;
        var stacks = ItemRecipeCapability.CAP.of(contents.get(0).content).getItems();
        return stacks.length == 1 ? ForgeRegistries.ITEMS.getKey(stacks[0].getItem()) : null;
    }

    /** There are disassembly recipes, none for an item two assembling recipes make, none for a component. */
    @GameTest(template = "empty_12", timeoutTicks = 200)
    public static void disassemblyReversesOnlyUnambiguousAssembly(GameTestHelper helper) {
        var back = recipes(helper, GTNAGtoMegaRecipeTypes.DISASSEMBLY_RECIPES);
        helper.assertTrue(back.size() > 100, "only " + back.size() + " disassembly recipes");
        Map<ResourceLocation, Integer> made = new HashMap<>();
        for (var type : new GTRecipeType[] { GTRecipeTypes.ASSEMBLER_RECIPES, GTRecipeTypes.ASSEMBLY_LINE_RECIPES })
            for (var recipe : recipes(helper, type)) {
                var item = onlyItem(recipe, false);
                if (item != null) made.merge(item, 1, Integer::sum);
            }
        for (var recipe : back) {
            var item = onlyItem(recipe, true);
            helper.assertTrue(item != null, recipe.getId() + " takes one item apart");
            helper.assertTrue(made.getOrDefault(item, 0) == 1,
                    recipe.getId() + ": " + item + " is made by " + made.getOrDefault(item, 0) + " recipes");
            helper.assertTrue(!item.getPath().contains("_electric_motor") && !item.getPath().contains("_frame"),
                    recipe.getId() + ": components are never taken apart");
            helper.assertTrue(!recipe.getOutputContents(ItemRecipeCapability.CAP).isEmpty() ||
                    !recipe.getOutputContents(
                            com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability.CAP).isEmpty(),
                    recipe.getId() + " gives something back");
        }
        helper.succeed();
    }

    /** Each Plasma Forge catalyst has a shock version that takes a quarter of the Mixer's time. */
    @GameTest(template = "empty_12", timeoutTicks = 200)
    public static void shockMakesTheCatalystsFaster(GameTestHelper helper) {
        var manager = helper.getLevel().getServer().getRecipeManager();
        for (String id : new String[] { "dtcc", "dtpc", "dtrc", "dtec", "dtsc" }) {
            var mixer = manager.byKey(GTNACORE.id("mixer/godforge_chain/" + id)).orElse(null);
            var shock = manager.byKey(GTNACORE.id("dimensionally_transcendent_shock/" + id)).orElse(null);
            helper.assertTrue(mixer instanceof GTRecipe, "the Mixer makes " + id);
            helper.assertTrue(shock instanceof GTRecipe, "the shock makes " + id);
            helper.assertTrue(((GTRecipe) shock).getType() ==
                    GTNAGtoMegaRecipeTypes.DIMENSIONALLY_TRANSCENDENT_SHOCK_RECIPES, id + " is a shock recipe");
            helper.assertTrue(((GTRecipe) shock).duration * 4 <= ((GTRecipe) mixer).duration,
                    id + ": shock takes a quarter of the Mixer's time");
        }
        helper.succeed();
    }

    /** Eight depths of Bedrockium, each giving more dust than it wears drill heads. */
    @GameTest(template = "empty_12", timeoutTicks = 200)
    public static void bedrockRigDrillsBedrockium(GameTestHelper helper) {
        var rig = recipes(helper, GTNAGtoMegaRecipeTypes.BEDROCK_DRILLING_RIG_RECIPES);
        helper.assertTrue(rig.size() == 8, rig.size() + " bedrock drilling recipes, expected 8");
        for (var recipe : rig) {
            var out = onlyItem(recipe, false);
            helper.assertTrue(out != null && out.getPath().equals("bedrockium_dust"),
                    recipe.getId() + " gives Bedrockium dust, not " + out);
        }
        helper.succeed();
    }
}

package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import com.lowdragmc.lowdraglib.gui.widget.Widget;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.recipeui.GTNARecipeScreens;
import com.typeomega.lib.ui.IllustratedPanel;
import com.typeomega.lib.ui.IllustratedRecipeUI;
import com.typeomega.lib.ui.PanelLayout;

import java.io.IOException;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * Illustrated recipe screens of GTNA (D-435): every layout has valid slots inside its picture, the PNG matches
 * the layout dimensions, and every registered recipe of that type fits within the layout's IO slots.
 */
@GameTestHolder(GTNACORE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GTNARecipeScreensGameTests {

    private static final String TEMPLATE = "empty_12";

    private GTNARecipeScreensGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void gtnaRecipeScreensMountAndFitEveryRecipe(GameTestHelper h) {
        var layouts = GTNARecipeScreens.layouts();
        h.assertTrue(layouts.size() == 19, "expected 19 GTNA illustrated recipe screens, got " + layouts.size());
        var recipes = h.getLevel().getServer().getRecipeManager().getRecipes();

        for (var entry : layouts.entrySet()) {
            GTRecipeType type = entry.getKey();
            PanelLayout layout = entry.getValue();
            String id = type.registryName.toString();

            h.assertTrue(type.getRecipeUI() instanceof IllustratedRecipeUI,
                    id + " must use IllustratedRecipeUI");
            h.assertTrue(layout.problems().isEmpty(), id + " layout problems: " + layout.problems());
            h.assertTrue(layout.art() != null, id + " needs art");

            String resource = "/assets/" + layout.art().getNamespace() + "/" + layout.art().getPath();
            try (var in = GTNARecipeScreensGameTests.class.getResourceAsStream(resource)) {
                h.assertTrue(in != null, "missing texture " + resource);
                var img = ImageIO.read(in);
                h.assertTrue(img != null && img.getWidth() == layout.width() && img.getHeight() == layout.height(),
                        id + " texture size mismatch: expected " + layout.width() + "x" + layout.height());
            } catch (IOException e) {
                throw new IllegalStateException("failed to read " + resource, e);
            }

            var ui = (IllustratedRecipeUI) type.getRecipeUI();
            IllustratedPanel panel = ui.createPanel();
            for (Widget child : panel.widgets) {
                var p = child.getSelfPosition();
                h.assertTrue(p.x >= 0 && p.y >= 0 &&
                        p.x + child.getSizeWidth() <= panel.getSizeWidth() &&
                        p.y + child.getSizeHeight() <= panel.getSizeHeight(),
                        id + " widget " + child.getId() + " at " + p + " leaves panel");
            }

            int maxItemIn = layout.slots(PanelLayout.Kind.ITEM, PanelLayout.Role.INPUT).size();
            int maxItemOut = layout.slots(PanelLayout.Kind.ITEM, PanelLayout.Role.OUTPUT).size();
            int maxFluidIn = layout.slots(PanelLayout.Kind.FLUID, PanelLayout.Role.INPUT).size();
            int maxFluidOut = layout.slots(PanelLayout.Kind.FLUID, PanelLayout.Role.OUTPUT).size();

            for (var r : recipes) {
                if (r instanceof GTRecipe gt && gt.getType() == type) {
                    int itemIn = gt.inputs.getOrDefault(ItemRecipeCapability.CAP, List.of()).size();
                    int itemOut = gt.outputs.getOrDefault(ItemRecipeCapability.CAP, List.of()).size();
                    int fluidIn = gt.inputs.getOrDefault(FluidRecipeCapability.CAP, List.of()).size();
                    int fluidOut = gt.outputs.getOrDefault(FluidRecipeCapability.CAP, List.of()).size();
                    h.assertTrue(itemIn <= maxItemIn && itemOut <= maxItemOut &&
                            fluidIn <= maxFluidIn && fluidOut <= maxFluidOut,
                            id + " recipe " + gt.id + " exceeds layout IO");
                }
            }
        }
        h.succeed();
    }
}

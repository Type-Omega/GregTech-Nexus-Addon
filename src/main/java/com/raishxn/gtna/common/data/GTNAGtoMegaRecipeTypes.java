package com.raishxn.gtna.common.data;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTSoundEntries;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.data.recipe.GTNADisassembly;

import static com.lowdragmc.lowdraglib.gui.texture.ProgressTexture.FillDirection.LEFT_TO_RIGHT;

/**
 * Recipe types after GTO's ideas, for the megastructures of Type Omega (and any other machine): Disassembly (the
 * reverse of assembling), Dimensionally Transcendent Shock (the Plasma Forge catalysts in bulk) and the Bedrock
 * Drilling Rig (Bedrockium mined, as in GTNH). The recipes are GTNA's own; only the ideas come from GTOCore (LGPLv3).
 */
public final class GTNAGtoMegaRecipeTypes {

    public static final GTRecipeType DISASSEMBLY_RECIPES = GTNARecipeType.register("disassembly",
            GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(1, 16, 0, 4).setEUIO(IO.IN)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW_MULTIPLE, LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.ASSEMBLER);

    public static final GTRecipeType DIMENSIONALLY_TRANSCENDENT_SHOCK_RECIPES = GTNARecipeType.register(
            "dimensionally_transcendent_shock", GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(9, 1, 6, 1).setEUIO(IO.IN)
            .setProgressBar(GuiTextures.PROGRESS_BAR_BATH, LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.MIXER);

    public static final GTRecipeType BEDROCK_DRILLING_RIG_RECIPES = GTNARecipeType.register("bedrock_drilling_rig",
            GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(2, 1, 0, 0).setEUIO(IO.IN)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.MACERATOR);

    // EN: The shock version of each catalyst takes a quarter of the Mixer's time, so the same EU/t costs a quarter of
    // EN: the EU: that is the shortcut the megastructure buys. Hooked on the Mixer so both stay in step.
    // PT: A versão shock de cada catalisador leva um quarto do tempo do Mixer, então o mesmo EU/t custa um quarto do
    // PT: EU: é o atalho que a megaestrutura compra. Pendurada no Mixer para as duas andarem juntas.
    // ZH: 每种催化剂的震荡版本只需混合机四分之一的时间，同样的 EU/t 只消耗四分之一的 EU：这正是巨构带来的捷径。
    // ZH: 挂在混合机上，使两者保持同步。
    static final int SHOCK_TIME_DIVISOR = 4;

    static {
        var mixer = GTRecipeTypes.MIXER_RECIPES;
        var previousMixer = mixer.recipeBuilder("gtna_probe").onSave;
        mixer.onRecipeBuild((builder, provider) -> {
            if (previousMixer != null) previousMixer.accept(builder, provider);
            if (!builder.id.getNamespace().equals(GTNACORE.MOD_ID) ||
                    !builder.id.getPath().startsWith("godforge_chain/dt"))
                return;
            var shock = DIMENSIONALLY_TRANSCENDENT_SHOCK_RECIPES.copyFrom(builder);
            shock.id = GTNACORE.id(builder.id.getPath().substring("godforge_chain/".length()));
            shock.duration(Math.max(1, builder.duration / SHOCK_TIME_DIVISOR)).save(provider);
        });
        for (var assembling : new GTRecipeType[] { GTRecipeTypes.ASSEMBLER_RECIPES,
                GTRecipeTypes.ASSEMBLY_LINE_RECIPES }) {
            var previous = assembling.recipeBuilder("gtna_probe").onSave;
            assembling.onRecipeBuild((builder, provider) -> {
                if (previous != null) previous.accept(builder, provider);
                GTNADisassembly.record(builder, provider);
            });
        }
    }

    private GTNAGtoMegaRecipeTypes() {}

    /** Loads the class, so the types and the hooks exist before the recipes are built. */
    public static void init() {}
}

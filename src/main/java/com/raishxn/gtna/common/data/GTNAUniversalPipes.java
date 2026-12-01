package com.raishxn.gtna.common.data;

import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.item.PipeBlockItem;
import com.gregtechceu.gtceu.common.data.models.GTModels;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import com.gregtechceu.gtceu.data.recipe.VanillaRecipeHelper;

import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.world.level.block.Blocks;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.api.registry.GTNARegistry;
import com.raishxn.gtna.common.pipelike.universal.UniversalPipeBlock;
import com.raishxn.gtna.common.pipelike.universal.UniversalPipeBlockEntity;
import com.raishxn.gtna.common.pipelike.universal.UniversalPipeType;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;

import java.util.function.Consumer;

/** Universal Pipes, ported from GTOCore (LGPLv3, with the GTO team's permission). */
public final class GTNAUniversalPipes {

    @SuppressWarnings("unchecked")
    public static final BlockEntry<UniversalPipeBlock>[] UNIVERSAL_PIPES = new BlockEntry[UniversalPipeType.VALUES.length];

    static {
        for (var type : UniversalPipeType.VALUES) {
            int rgb = type.material.getMaterialRGB();
            UNIVERSAL_PIPES[type.ordinal()] = GTNARegistry.REGISTRATE
                    .block("%s_universal_pipe".formatted(type.getSerializedName()),
                            p -> new UniversalPipeBlock(p, type))
                    .initialProperties(() -> Blocks.IRON_BLOCK)
                    .properties(p -> p.dynamicShape().noOcclusion().forceSolidOn())
                    .gtBlockstate(GTModels::createPipeBlockModel)
                    .defaultLoot()
                    .tag(CustomTags.MINEABLE_WITH_CONFIG_VALID_PICKAXE_WRENCH)
                    .addLayer(() -> RenderType::cutoutMipped)
                    .color(() -> UniversalPipeBlock::tintedColor)
                    .item(PipeBlockItem::new)
                    .model(NonNullBiConsumer.noop())
                    .color(() -> () -> (ItemColor) (stack, index) -> index == 0 || index == 1 ? rgb : -1)
                    .build()
                    .register();
        }
    }

    public static final BlockEntityEntry<UniversalPipeBlockEntity> UNIVERSAL_PIPE_BE = GTNARegistry.REGISTRATE
            .blockEntity("universal_pipe", UniversalPipeBlockEntity::new)
            .validBlocks(UNIVERSAL_PIPES)
            .register();

    private GTNAUniversalPipes() {}

    public static void init() {}

    public static void addRecipes(Consumer<FinishedRecipe> provider) {
        for (var type : UniversalPipeType.VALUES) {
            VanillaRecipeHelper.addShapedRecipe(provider, GTNACORE.id(type.getSerializedName() + "_universal_pipe"),
                    UNIVERSAL_PIPES[type.ordinal()].asStack(),
                    "PPP", "I F", "PPP",
                    'P', new MaterialEntry(TagPrefix.plate, type.material),
                    'I', new MaterialEntry(TagPrefix.pipeNormalItem, type.itemPipe),
                    'F', new MaterialEntry(TagPrefix.pipeNormalFluid, type.fluidPipe));
        }
    }
}

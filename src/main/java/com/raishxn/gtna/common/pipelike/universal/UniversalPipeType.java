package com.raishxn.gtna.common.pipelike.universal;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.pipenet.IPipeType;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import com.raishxn.gtna.GTNACORE;
import org.jetbrains.annotations.NotNull;

/**
 * Universal Pipe tiers, from GTOCore (LGPLv3): each tier doubles the rate, 64 items and 64 B of fluid per second at
 * the first. Built from plates of {@link #material}, a normal item pipe and a normal fluid pipe of the tier.
 */
public enum UniversalPipeType implements IPipeType<UniversalPipeProperties>, StringRepresentable {

    MANGANESE(GTMaterials.Manganese, GTMaterials.Tin, GTMaterials.Lead),
    GALLIUM(GTMaterials.Gallium, GTMaterials.Brass, GTMaterials.Bronze),
    BISMUTH_BRONZE(GTMaterials.BismuthBronze, GTMaterials.Electrum, GTMaterials.Steel),
    PALLADIUM(GTMaterials.Palladium, GTMaterials.Platinum, GTMaterials.StainlessSteel),
    RHODIUM(GTMaterials.Rhodium, GTMaterials.Ultimet, GTMaterials.Titanium),
    YTTRIUM_BARIUM_CUPRATE(GTMaterials.YttriumBariumCuprate, GTMaterials.Osmiridium, GTMaterials.TungstenSteel);

    public static final ResourceLocation TYPE_ID = GTNACORE.id("universal");
    public static final UniversalPipeType[] VALUES = values();
    // EN: GTO numbers: 64 per second at the first tier, doubling each tier; fluid counts buckets.
    // PT: Números do GTO: 64 por segundo no primeiro tier, dobrando a cada tier; fluido conta baldes.
    // ZH: GTO 数值：首档每秒 64，每档翻倍；流体按桶计。
    private static final long BASE_RATE = 64;

    public final Material material;
    public final Material itemPipe;
    public final Material fluidPipe;
    public final UniversalPipeProperties properties;

    UniversalPipeType(Material material, Material itemPipe, Material fluidPipe) {
        this.material = material;
        this.itemPipe = itemPipe;
        this.fluidPipe = fluidPipe;
        long rate = BASE_RATE << ordinal();
        this.properties = new UniversalPipeProperties(rate, rate * 1000);
    }

    @Override
    public float getThickness() {
        return 0.625F;
    }

    @Override
    public UniversalPipeProperties modifyProperties(UniversalPipeProperties baseProperties) {
        return properties;
    }

    @Override
    public boolean isPaintable() {
        return true;
    }

    @Override
    public ResourceLocation type() {
        return TYPE_ID;
    }

    @Override
    public @NotNull String getSerializedName() {
        return material.getName();
    }
}

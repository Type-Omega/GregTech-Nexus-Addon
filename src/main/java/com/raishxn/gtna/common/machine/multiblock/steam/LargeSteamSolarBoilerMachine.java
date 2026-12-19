package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

import com.raishxn.gtna.api.machine.multiblock.GTNAPartAbility;
import com.raishxn.gtna.client.renderer.GTNATextures;
import com.raishxn.gtna.common.data.GTNABlocks;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static com.gregtechceu.gtceu.api.machine.multiblock.PartAbility.EXPORT_FLUIDS;
import static com.gregtechceu.gtceu.api.machine.multiblock.PartAbility.IMPORT_FLUIDS;

public class LargeSteamSolarBoilerMachine extends WorkableMultiblockMachine implements IDisplayUIMachine {

    public static final int MAX_SIDE = 63;
    public static final int MAX_BACK = 125;
    public static final int TICK_INTERVAL = 20;

    private int lDist;
    private int rDist;
    private int bDist;
    private int sunlit;
    /**
     * Steam produced per <b>second</b> (mB/s). The recipe makes {@code sunlit * STEAM_PER_CELL} mB
     * every {@link #TICK_INTERVAL} ticks, so the per-second rate is that batch scaled by 20/tick
     * interval — for the current 20-tick cycle it is exactly the batch amount. The old code
     * multiplied by 20 (a 20x over-report) and every reader, including Jade, disagreed with the
     * actual recipe output.
     */
    private long steamPerSecond;
    private long waterPerSecond;
    private int cachedSunlit;
    private boolean formed;
    private boolean missingWater;
    private long waterRemainder;

    public LargeSteamSolarBoilerMachine(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) {
            subscribeServerTick(this::updateSolarLogic);
        }
    }

    private void updateStructureDimensions() {
        Level world = getLevel();
        if (world == null) {
            return;
        }

        Direction front = getFrontFacing();
        Direction back = front.getOpposite();
        Direction left = front.getCounterClockWise();
        Direction right = left.getOpposite();

        this.bDist = calculateDistance(world, getPos(), back, MAX_BACK);
        this.lDist = calculateDistance(world, getPos().relative(back), left, MAX_SIDE);
        this.rDist = calculateDistance(world, getPos().relative(back), right, MAX_SIDE);
        this.formed = bDist >= 3 && lDist >= 1 && rDist >= 1;
    }

    private int calculateDistance(Level world, BlockPos start, Direction dir, int max) {
        int dist = 0;
        BlockPos.MutableBlockPos pos = start.mutable();
        for (int i = 1; i <= max; i++) {
            pos.move(dir);
            if (world.getBlockState(pos).is(GTNABlocks.SOLAR_BOILING_CELL.get())) {
                dist = i;
            } else {
                break;
            }
        }
        return dist;
    }

    @NotNull
    @Override
    public BlockPattern getPattern() {
        if (getLevel() != null) {
            updateStructureDimensions();
        }

        int safeL = formed ? lDist : 1;
        int safeR = formed ? rDist : 1;
        int safeB = formed ? bDist : 3;

        int totalWidth = safeL + safeR + 3;
        String boundary = "A".repeat(totalWidth);
        String middle = "A" + "B".repeat(totalWidth - 2) + "A";
        String controllerRow = "A".repeat(safeL + 1) + "~" + "A".repeat(safeR + 1);

        return FactoryBlockPattern.start(RelativeDirection.LEFT, RelativeDirection.UP, RelativeDirection.FRONT)
                .aisle(boundary)
                .aisle(middle).setRepeatable(safeB)
                .aisle(controllerRow)
                .where('~', Predicates.controller(Predicates.blocks(getDefinition().get())))
                .where('A', Predicates.blocks(GTBlocks.STEEL_HULL.get())
                        .or(Predicates.abilities(IMPORT_FLUIDS).setPreviewCount(1))
                        .or(Predicates.abilities(EXPORT_FLUIDS).setPreviewCount(1))
                        .or(Predicates.abilities(GTNAPartAbility.STEAM_EXPORT_FLUIDS).setPreviewCount(1)))
                .where('B', Predicates.blocks(GTNABlocks.SOLAR_BOILING_CELL.get()))
                .build();
    }

    @Override
    protected RecipeLogic createRecipeLogic(Object... args) {
        return new RecipeLogic(this);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        updateStructureDimensions();
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        this.formed = false;
        this.sunlit = 0;
        this.cachedSunlit = 0;
        this.steamPerSecond = 0;
        this.waterPerSecond = 0;
        this.missingWater = false;
        this.waterRemainder = 0;
    }

    private void updateSolarLogic() {
        if (!isFormed() || !isWorkingEnabled()) {
            return;
        }
        if (bDist < 3 || lDist < 1 || rDist < 1) {
            updateStructureDimensions();
        }
        // EN: recount sunlit cells only once per TICK_INTERVAL to keep TPS cheap.
        // PT: reconta as células ao sol só uma vez por TICK_INTERVAL para manter o TPS leve.
        // ZH: 每隔 TICK_INTERVAL 重新统计一次受日照单元以节省 TPS。
        if (getOffsetTimer() % TICK_INTERVAL == 0) {
            if (!isDaytime()) {
                cachedSunlit = 0;
                sunlit = 0;
                steamPerSecond = 0;
                waterPerSecond = 0;
                missingWater = false;
                return;
            }
            cachedSunlit = calculateSunlitArea();
            sunlit = cachedSunlit;
            if (cachedSunlit <= 0) {
                steamPerSecond = 0;
                waterPerSecond = 0;
                missingWater = false;
                return;
            }
        }
        if (cachedSunlit <= 0 || this.recipeLogic.isWorking()) {
            return;
        }

        // EN: emit steam every tick so small ULV/LV export hatches (8B/16B) never overflow a 20-tick batch.
        // PT: emite vapor a cada tick para hatches ULV/LV (8B/16B) não estourarem com um lote de 20 ticks.
        // ZH: 每 tick 产出蒸汽，避免小型 ULV/LV 输出仓（8B/16B）装不下 20 tick 的单次批次。
        GTRecipe recipe = createSolarRecipePerTick();
        this.recipeLogic.setupRecipe(recipe);
        this.missingWater = !this.recipeLogic.isWorking();
    }

    private boolean isDaytime() {
        return getLevel() != null && getLevel().isDay() && !getLevel().isRaining();
    }

    private int calculateSunlitArea() {
        int count = 0;
        Level level = getLevel();
        if (level == null) {
            return 0;
        }
        BlockPos pos = getPos();
        Direction back = getFrontFacing().getOpposite();
        Direction left = getFrontFacing().getCounterClockWise();
        Direction right = left.getOpposite();
        for (int b = 1; b <= bDist; b++) {
            BlockPos rowPos = pos.relative(back, b);
            if (level.canSeeSky(rowPos.above())) {
                count++;
            }
            for (int l = 1; l <= lDist; l++) {
                if (level.canSeeSky(rowPos.relative(left, l).above())) {
                    count++;
                }
            }
            for (int r = 1; r <= rDist; r++) {
                if (level.canSeeSky(rowPos.relative(right, r).above())) {
                    count++;
                }
            }
        }
        return count;
    }

    private GTRecipe createSolarRecipePerTick() {
        long steamPerCycle = (long) cachedSunlit * steamPerCell();
        steamPerSecond = steamPerCycle * 20L / TICK_INTERVAL;
        int steamOut = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, steamPerSecond / 20L));

        int steamPerWater = Math.max(1, ConfigHolder.INSTANCE.machines.largeBoilers.steamPerWater);
        long totalNumerator = steamOut + waterRemainder;
        int waterIn = (int) (totalNumerator / steamPerWater);
        waterRemainder = totalNumerator % steamPerWater;
        if (waterIn <= 0 && steamOut > 0) {
            waterIn = 1;
        }
        waterPerSecond = (long) Math.ceil((double) steamPerSecond / steamPerWater);

        return GTRecipeBuilder.of(GTCEu.id("large_steam_solar_boiler"), getRecipeType())
                .inputFluids(new FluidStack(Fluids.WATER, waterIn))
                .outputFluids(GTMaterials.Steam.getFluid(steamOut))
                .duration(1)
                .buildRawRecipe();
    }

    /**
     * mB of steam produced per sunlit cell per cycle, from the GTNA config. The original hardcoded
     * value was 200; the default is now 4,000 (20x) because a 41x42 field only made ~312,000 mB/s,
     * far too little for the structure's cost.
     */
    private static int steamPerCell() {
        return com.raishxn.gtna.config.ConfigHolder.INSTANCE.machines.solarBoilerSteamPerCell;
    }

    /** Sunlit solar boiling cells counted at the last cycle; 0 at night or in the rain. */
    public int getSunlitCells() {
        return sunlit;
    }

    /** Steam produced per second (mB/s), matching the recipe's actual output. */
    public long getSteamPerSecond() {
        return steamPerSecond;
    }

    /** Steam the recipe dumps in one cycle (mB per {@link #TICK_INTERVAL} ticks). */
    public long getSteamPerCycle() {
        return (long) sunlit * steamPerCell();
    }

    @Override
    public ModularUI createUI(Player entityPlayer) {
        ModularUI ui = IDisplayUIMachine.super.createUI(entityPlayer);
        // The addon logo in the bottom-right corner of the machine screen (GTNL convention).
        ui.widget(GTNATextures.logo(151, 107));
        return ui;
    }

    @Override
    public void addDisplayText(@NotNull List<Component> textList) {
        IDisplayUIMachine.super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(Component.translatable("gtna.machine.large_steam_solar_boiler.size", (lDist + rDist + 3),
                    (bDist + 2)));
            textList.add(Component.translatable("gtna.machine.large_steam_solar_boiler.sunlit", sunlit));
            textList.add(Component.translatable("gtna.machine.large_steam_solar_boiler.production", steamPerSecond));
            textList.add(Component.translatable("gtna.machine.large_steam_solar_boiler.water", waterPerSecond));
            if (sunlit <= 0) {
                textList.add(Component.translatable("gtna.machine.large_steam_solar_boiler.idle"));
            } else if (missingWater) {
                textList.add(Component.translatable("gtna.machine.large_steam_solar_boiler.no_water"));
            }
        }
    }
}

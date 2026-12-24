package com.raishxn.gtna.common.machine.multiblock.electric;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** GTOCore Greenhouse: daylight gates growth and dim skylight slows an active crop. */
public final class GreenhouseMachine extends WorkableElectricMultiblockMachine {

    /** Below this sky light an active crop loses progress every second. */
    public static final int DIM_LIGHT = 13;
    public static final int DIM_REGRESS_TICKS = 10;

    private int skyLight = 15;

    public GreenhouseMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    protected RecipeLogic createRecipeLogic(Object... args) {
        return new GreenhouseRecipeLogic(this);
    }

    private int readSkyLight() {
        Level level = getLevel();
        if (level == null) return skyLight;
        int light = 15;
        // EN: Sample directly above the real roof of the formed Greenhouse (works with the reworked taller layout).
        // PT: Amostra diretamente acima do teto real da Estufa formada (funciona com o novo layout mais alto).
        // ZH: 直接在已成型温室的真实屋顶上方采样（兼容重制后的更高结构布局）。
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        int maxY = getPos().getY();
        for (BlockPos p : getMultiblockState().getCache()) {
            if (p.getX() < minX) minX = p.getX();
            if (p.getX() > maxX) maxX = p.getX();
            if (p.getZ() < minZ) minZ = p.getZ();
            if (p.getZ() > maxZ) maxZ = p.getZ();
            if (p.getY() > maxY) maxY = p.getY();
        }
        BlockPos center = minX <= maxX
                ? new BlockPos((minX + maxX) / 2, maxY + 1, (minZ + maxZ) / 2)
                : getPos().relative(getFrontFacing().getOpposite(), 2).above(4);
        int skyDarken = level.dimension() == Level.OVERWORLD ? level.getSkyDarken() : 0;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos sample = center.offset(x, 0, z);
                // Inspect the space above the roof directly. A solid cover blocks daylight
                // immediately, even before the light engine updates brightness.
                boolean openSky = true;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, sample.getX(), sample.getZ());
                BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
                for (int y = sample.getY(); y < top; y++) {
                    above.set(sample.getX(), y, sample.getZ());
                    if (level.getBlockState(above).getLightBlock(level, above) >= 15) {
                        openSky = false;
                        break;
                    }
                }
                int cellLight = openSky ? Math.max(0, 15 - 2 * skyDarken) : 0;
                light = Math.min(light, cellLight);
            }
        }
        skyLight = light;
        return light;
    }

    public int getCurrentIllumination() {
        return readSkyLight();
    }

    @Override
    public boolean beforeWorking(@Nullable GTRecipe recipe) {
        return readSkyLight() > 0 && super.beforeWorking(recipe);
    }

    @Override
    public boolean onWorking() {
        if (getOffsetTimer() % 20 == 0) {
            int light = readSkyLight();
            if (getRecipeLogic() instanceof GreenhouseRecipeLogic logic) {
                if (light == 0) logic.regressToStart();
                else if (light < DIM_LIGHT) logic.regressTenTicks();
            }
        }
        return super.onWorking();
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        textList.add(Component.translatable("gtna.machine.greenhouse.skylight", readSkyLight()));
    }

    private static final class GreenhouseRecipeLogic extends RecipeLogic {

        private GreenhouseRecipeLogic(GreenhouseMachine machine) {
            super(machine);
        }

        private void regressToStart() {
            progress = 0;
        }

        private void regressTenTicks() {
            progress = Math.max(0, progress - DIM_REGRESS_TICKS);
        }
    }
}

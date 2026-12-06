package com.raishxn.gtna.common.machine.multiblock.steam;

import com.gregtechceu.gtceu.api.GTValues;

/**
 * Parallel, time, EU and recipe tier of the steam multiblocks, read by the recipe logic and by the tooltips, so both
 * always show the same numbers. The pack's {@code GTNASteamBalance} scales parallel and time at run time.
 */
public final class LargeSteamSpecs {

    /** Casing tier of a bronze structure (GTNL {@code tierMachine == 1}). */
    public static final int BRONZE = 1;
    /** Casing tier of a steel (high-pressure) structure (GTNL {@code tierMachine == 2}). */
    public static final int STEEL = 2;
    /** GTNL's steam overclock: {@code recipeOcCount} goes from 0 to this. */
    public static final int MAX_STEAM_OVERCLOCK = 4;

    /**
     * @param bronzeParallel  parallel a bronze structure starts at, and its cap
     * @param steelParallel   cap of the [+] button when the whole structure is steel
     * @param durationDivisor recipe time is divided by this (and by the casing tier when {@code tierScaled})
     * @param euFactor        recipe EU/t is multiplied by this (and by the casing tier when {@code euTierScaled})
     * @param tierScaled      time divided by the casing tier (GTNL {@code / tierMachine})
     * @param euTierScaled    EU multiplied by the casing tier (GTNL {@code * tierMachine})
     * @param bronzeTier      highest voltage tier of recipe accepted in bronze (GTNL {@code getTierRecipes()})
     * @param steelTier       the same in steel
     * @param overclock       whether the controller offers GTNL's steam overclock
     */
    public record Spec(int bronzeParallel, int steelParallel, double durationDivisor, double euFactor,
                       boolean tierScaled, boolean euTierScaled, int bronzeTier, int steelTier,
                       boolean overclock) {

        public int parallelCap(int casingTier) {
            return casingTier >= STEEL ? steelParallel : bronzeParallel;
        }

        public double durationMultiplier(int casingTier) {
            return 1.0 / durationDivisor / (tierScaled ? casingTier : 1);
        }

        public double euMultiplier(int casingTier) {
            return euFactor * (euTierScaled ? casingTier : 1);
        }

        public int recipeTier(int casingTier) {
            return casingTier >= STEEL ? steelTier : bronzeTier;
        }

        /** Parallel set when the controller is placed. */
        public int defaultParallel() {
            return bronzeParallel;
        }

        /** Highest parallel the [+] button reaches (steel). */
        public int maxParallel() {
            return steelParallel;
        }
    }

    /** A GTNL large steam machine: time and EU scale with the casing tier, steam overclock on. */
    static Spec gtnl(int bronze, int steel, double divisor, double eu, int bronzeTier, int steelTier) {
        return new Spec(bronze, steel, divisor, eu, true, true, bronzeTier, steelTier, true);
    }

    /** A machine whose numbers do not come from GTNL: no tier scaling, no recipe tier cap, no steam overclock. */
    public static Spec fixed(int defaultParallel, int maxParallel, double durationMultiplier) {
        return new Spec(defaultParallel, maxParallel, 1.0 / durationMultiplier, 1.0, false, false, GTValues.MAX,
                GTValues.MAX, false);
    }

    // EN: GTNL numbers (getMaxParallelRecipes, getDurationModifier, getEUtDiscount, getTierRecipes of each
    // EN: GTNL machine); the recipe tier is a voltage tier, GT5 calls setAvailableVoltage(V[getTierRecipes()]).
    // PT: Números do GTNL (getMaxParallelRecipes, getDurationModifier, getEUtDiscount, getTierRecipes de cada
    // PT: máquina); o tier de receita é de voltagem, o GT5 chama setAvailableVoltage(V[getTierRecipes()]).
    // ZH: 数值来自 GTNL（各机器的 getMaxParallelRecipes、getDurationModifier、getEUtDiscount、getTierRecipes）；
    // ZH: 配方等级是电压等级，GT5 调用 setAvailableVoltage(V[getTierRecipes()])。
    public static final Spec CRUSHER = gtnl(128, 256, 10.0, 0.8, GTValues.MV, GTValues.HV);
    public static final Spec FURNACE = gtnl(128, 256, 10.0, 0.5, GTValues.HV, GTValues.HV);
    public static final Spec ALLOY_SMELTER = gtnl(16, 32, 1.43, 0.8, GTValues.HV, GTValues.HV);
    public static final Spec HAMMER = gtnl(32, 48, 1.33, 0.75, GTValues.MV, GTValues.MV);
    public static final Spec COMPRESSOR = gtnl(16, 32, 2.0, 0.8, GTValues.MV, GTValues.MV);
    public static final Spec EXTRACTOR = gtnl(16, 32, 1.33, 0.9, GTValues.MV, GTValues.MV);
    public static final Spec ORE_WASHER = gtnl(32, 64, 20.0, 0.6, GTValues.MV, GTValues.MV);
    /** HV mode adds 1 to tier and EU, takes 0.25 off the time and gives 32 parallel in steel (LargeSteamMixer). */
    public static final Spec MIXER = gtnl(8, 16, 0.67, 1.0, GTValues.LV, GTValues.MV);
    public static final int MIXER_HV_STEEL_PARALLEL = 32;
    public static final double MIXER_HV_DURATION_BONUS = 0.25;
    public static final Spec CENTRIFUGE = gtnl(16, 32, 1.43, 1.0, GTValues.MV, GTValues.MV);
    public static final Spec THERMAL_CENTRIFUGE = gtnl(32, 64, 4.0, 0.8, GTValues.HV, GTValues.HV);
    public static final Spec BATH = gtnl(16, 32, 1.25, 0.8, GTValues.LuV, GTValues.LuV);
    public static final Spec LATHE = gtnl(8, 16, 1.11, 0.95, GTValues.MV, GTValues.MV);
    // GTNL's cutting machine does not multiply its EU by the casing tier.
    public static final Spec CUTTING = new Spec(8, 16, 1.11, 1.0, true, false, GTValues.MV, GTValues.MV, true);
    public static final Spec BENDING = gtnl(8, 16, 1.05, 0.95, GTValues.MV, GTValues.MV);
    public static final Spec EXTRUDER = gtnl(8, 16, 1.11, 0.95, GTValues.MV, GTValues.MV);
    public static final Spec WIREMILL = gtnl(4, 8, 1.11, 0.85, GTValues.MV, GTValues.MV);
    public static final Spec SIFTER = gtnl(16, 32, 1.33, 0.8, GTValues.HV, GTValues.HV);
    public static final Spec FORMING_PRESS = gtnl(16, 32, 1.25, 0.9, GTValues.LV, GTValues.MV);
    public static final Spec CIRCUIT_ASSEMBLER = gtnl(16, 16, 1.11, 1.25, GTValues.LV, GTValues.HV);
    // GTNL's mega compressor has one casing tier: neither time nor EU scale with it.
    public static final Spec MEGA_COMPRESSOR = new Spec(256, 256, 1.0, 1.0, false, false, GTValues.EV, GTValues.EV,
            true);

    // EN: GTNL steam utilities. getTierRecipes() is 14 (no cap). Cobbler = GTNL's SteamRockBreaker (8 parallel,
    // EN: time 1.6 / tier, EU 1.25 x tier); the lava maker and manufacturer run 4 parallel. GTNL sets no number for
    // EN: the woodcutter, and has no superheater: those keep GTNA's.
    // PT: Utilitários a vapor do GTNL. getTierRecipes() é 14 (sem teto). Cobbler = SteamRockBreaker do GTNL
    // PT: (8 paralelos, tempo 1,6 / tier, EU 1,25 x tier); a lava e a manufatura rodam 4 paralelos. O GTNL não dá
    // PT: número para o lenhador e não tem superaquecedor: os dois ficam com os do GTNA.
    // ZH: GTNL 蒸汽工具机。getTierRecipes() 为 14（无上限）。Cobbler 即 GTNL 的 SteamRockBreaker（8 并行，
    // ZH: 时间 1.6 / 等级，EU 1.25 x 等级）；造岩浆机和制造机为 4 并行。GTNL 未给伐木机数值，也没有过热器：沿用 GTNA。
    public static final Spec COBBLER = new Spec(8, 8, 1 / 1.6, 1.25, true, true, GTValues.MAX, GTValues.MAX, true);
    public static final Spec SUPERHEATER = fixed(32, 32, 1.0);
    public static final Spec WOODCUTTER = fixed(64, 64, 1.0);
    public static final Spec LAVA_MAKER = fixed(4, 4, 1.0);
    public static final Spec MANUFACTURER = fixed(4, 4, 1.0);
    public static final Spec CRACKING = gtnl(8, 16, 1.0, 1.0, GTValues.MAX, GTValues.MAX);

    private LargeSteamSpecs() {}
}

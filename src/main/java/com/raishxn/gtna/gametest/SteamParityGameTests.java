package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.GTNABlocks;
import com.raishxn.gtna.common.data.GTNAMachines;
import com.raishxn.gtna.common.machine.multiMachineBase.SteamMultiMachineBase;
import com.raishxn.gtna.common.machine.multiblock.steam.AdjustableSteamParallelMachine;
import com.raishxn.gtna.common.machine.multiblock.steam.LargeSteamMixer;
import com.raishxn.gtna.common.machine.multiblock.steam.LargeSteamSpecs;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GTNL parity of the large steam multiblocks: each one is built from its own preview in bronze and then in steel, and
 * parallel, time, EU and recipe tier must match GTNL's numbers, written here on their own (not read from
 * {@link LargeSteamSpecs}), so a spec that drifts from GTNL fails.
 */
@GameTestHolder(GTNACORE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SteamParityGameTests {

    private SteamParityGameTests() {}

    /** GTNL: parallel per casing tier, time = 1 / divisor / tier, EU = factor (x tier), getTierRecipes(). */
    record Gtnl(int bronzeParallel, int steelParallel, double divisor, double eu, boolean euPerTier,
                int bronzeTier, int steelTier) {

        double time(int tier) {
            return 1.0 / divisor / tier;
        }

        double euAt(int tier) {
            return eu * (euPerTier ? tier : 1);
        }
    }

    private static Gtnl gtnl(int b, int s, double divisor, double eu, int t1, int t2) {
        return new Gtnl(b, s, divisor, eu, true, t1, t2);
    }

    private static final Map<Block, Block> STEEL_OF = Map.of(
            GTBlocks.CASING_BRONZE_BRICKS.get(), GTBlocks.CASING_STEEL_SOLID.get(),
            GTBlocks.CASING_BRONZE_GEARBOX.get(), GTBlocks.CASING_STEEL_GEARBOX.get(),
            GTBlocks.CASING_BRONZE_PIPE.get(), GTBlocks.CASING_STEEL_PIPE.get(),
            GTBlocks.FIREBOX_BRONZE.get(), GTBlocks.FIREBOX_STEEL.get(),
            GTNABlocks.INDUSTRIAL_STEAM_CASING.get(), GTNABlocks.ADVANCED_INDUSTRIAL_STEAM_CASING.get(),
            ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.Bronze),
            ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.Steel));

    /** Builds a definition's preview at (1,1,1); {@link #toSteel()} swaps every bronze casing for its steel one. */
    static final class SteamRig {

        final GameTestHelper helper;
        final MultiblockMachineDefinition definition;
        final List<BlockPos> positions = new ArrayList<>();
        IMultiController controller;

        SteamRig(GameTestHelper helper, MultiblockMachineDefinition definition) {
            this.helper = helper;
            this.definition = definition;
            var shape = definition.getMatchingShapes().get(0).getBlocks();
            for (int x = 0; x < shape.length; x++) {
                for (int y = 0; y < shape[x].length; y++) {
                    for (int z = 0; z < shape[x][y].length; z++) {
                        var info = shape[x][y][z];
                        BlockPos pos = new BlockPos(x + 1, y + 1, z + 1);
                        if (info == null || info.getBlockState().isAir()) continue;
                        helper.setBlock(pos, info.getBlockState());
                        positions.add(pos);
                    }
                }
            }
            for (BlockPos pos : positions) {
                if (helper.getBlockState(pos).getBlock() == definition.getBlock() &&
                        machineAt(pos) instanceof IMultiController multi) {
                    controller = multi;
                }
            }
            helper.assertTrue(controller != null, definition.getId() + ": the preview has no controller");
        }

        MetaMachine machineAt(BlockPos pos) {
            return MetaMachine.getMachine(helper.getLevel(), helper.absolutePos(pos));
        }

        /** Checks the pattern and forms; false when the pattern does not match or the structure invalidated. */
        boolean form() {
            if (!controller.checkPatternWithLock()) return false;
            controller.onStructureFormed();
            return controller.isFormed();
        }

        void toSteel() {
            for (BlockPos pos : positions) {
                Block steel = STEEL_OF.get(helper.getBlockState(pos).getBlock());
                if (steel != null) helper.setBlock(pos, steel);
            }
        }

        /** The first item handler of the parts with this IO (steam buses are not GTCEu item buses). */
        NotifiableItemStackHandler items(IO io) {
            for (var part : controller.getParts()) {
                for (var list : part.getRecipeHandlers()) {
                    for (var handler : list.getCapability(ItemRecipeCapability.CAP)) {
                        if (handler instanceof NotifiableItemStackHandler inv && inv.getHandlerIO() == io) return inv;
                    }
                }
            }
            return null;
        }

        /** The steam tank of the Steam Input Hatch. */
        NotifiableFluidTank steamTank() {
            for (var part : controller.getParts()) {
                for (var list : part.getRecipeHandlers()) {
                    for (var handler : list.getCapability(FluidRecipeCapability.CAP)) {
                        if (handler instanceof NotifiableFluidTank tank && tank.getHandlerIO() == IO.IN) return tank;
                    }
                }
            }
            return null;
        }

        String error() {
            var error = controller.getMultiblockState().error;
            return error == null ? "no error" : error.getErrorInfo().getString() + " at " + error.getPos();
        }
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-3;
    }

    private static void assertTier(GameTestHelper h, AdjustableSteamParallelMachine m, Gtnl e, int tier,
                                   String name) {
        String at = name + (tier == 1 ? " (bronze)" : " (steel)");
        h.assertTrue(m.getCasingTier() == tier, at + ": casing tier " + m.getCasingTier());
        int cap = tier == 1 ? e.bronzeParallel() : e.steelParallel();
        h.assertTrue(m.getParallelCap() == cap, at + ": parallel cap " + m.getParallelCap() + ", GTNL " + cap);
        h.assertTrue(near(m.getRecipeDurationMultiplier(), e.time(tier)),
                at + ": time x" + m.getRecipeDurationMultiplier() + ", GTNL x" + e.time(tier));
        h.assertTrue(near(m.getRecipeEuMultiplier(), e.euAt(tier)),
                at + ": EU x" + m.getRecipeEuMultiplier() + ", GTNL x" + e.euAt(tier));
        int recipeTier = tier == 1 ? e.bronzeTier() : e.steelTier();
        h.assertTrue(m.getRecipeTierLimit() == recipeTier,
                at + ": recipe tier " + GTValues.VN[m.getRecipeTierLimit()] + ", GTNL " + GTValues.VN[recipeTier]);
    }

    /** Pushes [+] until it stops and returns the parallel reached. */
    private static int pressPlusToTop(AdjustableSteamParallelMachine m) {
        int last = -1;
        for (int i = 0; i < 16 && last != m.getMaxParallel(); i++) {
            last = m.getMaxParallel();
            m.stepParallel(true);
        }
        return m.getMaxParallel();
    }

    /** Bronze then steel: tier, parallel (start, cap and [+]), time, EU and recipe tier against GTNL. */
    static void checkBronzeAndSteel(GameTestHelper h, MultiblockMachineDefinition def, Gtnl e) {
        if (def == null) {
            h.fail("machine disabled by config");
            return;
        }
        SteamRig rig = new SteamRig(h, def);
        String name = def.getId().getPath();
        h.assertTrue(rig.form(), name + " must form in bronze: " + rig.error());
        var m = (AdjustableSteamParallelMachine) rig.controller;
        h.assertTrue(m.getMaxParallel() == e.bronzeParallel(),
                name + " must start at GTNL's bronze parallel " + e.bronzeParallel() + ", got " + m.getMaxParallel());
        assertTier(h, m, e, 1, name);
        h.assertTrue(pressPlusToTop(m) == e.bronzeParallel(), name + ": [+] must stop at the bronze cap in bronze");

        rig.toSteel();
        h.assertTrue(rig.form(), name + " must form in steel: " + rig.error());
        assertTier(h, m, e, 2, name);
        h.assertTrue(pressPlusToTop(m) == e.steelParallel(),
                name + ": [+] must reach GTNL's steel parallel " + e.steelParallel() + ", got " + m.getMaxParallel());
        h.succeed();
    }

    /** A steel GTNL machine shows its steel recipe tier and parallel, not GTNA's flat "2x speed" line. */
    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamSteelCasingLine(GameTestHelper h) {
        SteamRig rig = new SteamRig(h, GTNAMachines.LARGE_STEAM_CRUSHER);
        rig.toSteel();
        h.assertTrue(rig.form(), "steel crusher must form: " + rig.error());
        var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        ((AdjustableSteamParallelMachine) rig.controller).addDisplayText(lines);
        java.util.function.Predicate<String> has = key -> lines.stream()
                .anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t &&
                        t.getKey().equals(key));
        h.assertTrue(has.test("gtna.multiblock.steam.steel_casing"), "steel crusher must show the steel casing line");
        h.assertFalse(has.test("gtna.multiblock.steam.high_pressure"), "steel crusher must not claim a flat 2x speed");
        h.assertTrue(has.test("gtna.multiblock.steam.parallel_buttons"), "parallel buttons must be translated");
        h.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityCrusher(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_CRUSHER, gtnl(128, 256, 10, 0.8, GTValues.MV, GTValues.HV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityFurnace(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_FURNACE, gtnl(128, 256, 10, 0.5, GTValues.HV, GTValues.HV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityAlloySmelter(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_ALLOY_SMELTER,
                gtnl(16, 32, 1.43, 0.8, GTValues.HV, GTValues.HV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityHammer(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_HAMMER, gtnl(32, 48, 1.33, 0.75, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityCompressor(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_COMPRESSOR, gtnl(16, 32, 2, 0.8, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityExtractor(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_EXTRACTOR, gtnl(16, 32, 1.33, 0.9, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityOreWasher(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_ORE_WASHER, gtnl(32, 64, 20, 0.6, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityMixer(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_MIXER, gtnl(8, 16, 0.67, 1, GTValues.LV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityCentrifuge(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_CENTRIFUGE, gtnl(16, 32, 1.43, 1, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityThermalCentrifuge(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_THERMAL_CENTRIFUGE,
                gtnl(32, 64, 4, 0.8, GTValues.HV, GTValues.HV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityChemicalBath(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_BATH, gtnl(16, 32, 1.25, 0.8, GTValues.LuV, GTValues.LuV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityLathe(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_LATHE, gtnl(8, 16, 1.11, 0.95, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityCutting(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_CUTTING,
                new Gtnl(8, 16, 1.11, 1, false, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityBending(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_BENDING, gtnl(8, 16, 1.05, 0.95, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityExtruder(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_EXTRUDER, gtnl(8, 16, 1.11, 0.95, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityWiremill(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_WIREMILL, gtnl(4, 8, 1.11, 0.85, GTValues.MV, GTValues.MV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParitySifter(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_SIFTER, gtnl(16, 32, 1.33, 0.8, GTValues.HV, GTValues.HV));
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamParityFormingPress(GameTestHelper h) {
        checkBronzeAndSteel(h, GTNAMachines.LARGE_STEAM_FORMING_PRESS,
                gtnl(16, 32, 1.25, 0.9, GTValues.LV, GTValues.MV));
    }

    /** Machines built too large for a template, or without a steel tier: their specs against GTNL. */
    @GameTest(template = "empty_16", timeoutTicks = 40)
    public static void steamParitySpecsWithoutStructure(GameTestHelper h) {
        var ca = LargeSteamSpecs.CIRCUIT_ASSEMBLER;
        h.assertTrue(ca.parallelCap(1) == 16 && ca.parallelCap(2) == 16, "circuit assembler: 16 parallel (GTNL)");
        h.assertTrue(ca.recipeTier(1) == GTValues.LV && ca.recipeTier(2) == GTValues.HV,
                "circuit assembler: LV in bronze, HV in steel (GTNL)");
        h.assertTrue(near(ca.durationMultiplier(2), 1 / 1.11 / 2) && near(ca.euMultiplier(2), 2.5),
                "circuit assembler: time 1 / 1.11 / tier, EU 1.25 x tier (GTNL)");
        var mega = LargeSteamSpecs.MEGA_COMPRESSOR;
        h.assertTrue(mega.parallelCap(1) == 256 && mega.recipeTier(1) == GTValues.EV &&
                near(mega.durationMultiplier(2), 1) && near(mega.euMultiplier(2), 1),
                "mega compressor: 256 parallel, EV, time and EU x1 (GTNL)");
        var cobbler = LargeSteamSpecs.COBBLER;
        h.assertTrue(cobbler.parallelCap(1) == 8 && near(cobbler.durationMultiplier(1), 1.6) &&
                near(cobbler.euMultiplier(1), 1.25), "cobbler = GTNL rock breaker: 8 parallel, time 1.6, EU 1.25");
        var cracking = LargeSteamSpecs.CRACKING;
        h.assertTrue(cracking.parallelCap(1) == 8 && cracking.parallelCap(2) == 16 &&
                near(cracking.euMultiplier(2), 2), "cracking: 8/16 parallel, EU x tier (GTNL)");
        h.assertTrue(LargeSteamSpecs.LAVA_MAKER.maxParallel() == 4 && LargeSteamSpecs.MANUFACTURER.maxParallel() == 4,
                "lava maker and manufacturer: 4 parallel (GTNL)");
        h.succeed();
    }

    // --- Recipes: overclock, MV recipe, tier cap, steam hatch ---

    private static GTRecipe crushRecipe(String id, int eut) {
        return GTRecipeTypes.MACERATOR_RECIPES.recipeBuilder(GTNACORE.id("steam_parity_" + id))
                .inputItems(Items.ECHO_SHARD).outputItems(Items.AMETHYST_SHARD)
                .EUt(eut).duration(2000).buildRawRecipe();
    }

    private static SteamRig crusherWithShards(GameTestHelper h, int shards) {
        SteamRig rig = new SteamRig(h, GTNAMachines.LARGE_STEAM_CRUSHER);
        h.assertTrue(rig.form(), "crusher must form: " + rig.error());
        var in = rig.items(IO.IN);
        h.assertTrue(in != null, "crusher preview has no input bus");
        in.setStackInSlot(0, new ItemStack(Items.ECHO_SHARD, shards));
        return rig;
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamOverclockZeroAndFour(GameTestHelper h) {
        var m = (AdjustableSteamParallelMachine) crusherWithShards(h, 4).controller;
        GTRecipe recipe = crushRecipe("oc", 30);
        m.setSteamOverclock(0);
        GTRecipe oc0 = m.createThreadedRecipe(recipe);
        h.assertTrue(oc0 != null, "LV recipe must run in a bronze crusher");
        // GTNL bronze crusher: 2000 / 10 = 200 ticks, 30 x 0.8 = 24 EU/t per parallel, 4 parallels.
        h.assertTrue(oc0.duration == 200, "overclock 0: 200 ticks expected, got " + oc0.duration);
        long eu0 = RecipeHelper.getRealEUt(oc0).getTotalEU();
        h.assertTrue(eu0 == 96, "overclock 0: 96 EU/t expected (24 x 4 parallels), got " + eu0);
        m.setSteamOverclock(9);
        h.assertTrue(m.getSteamOverclock() == 4, "the steam overclock stops at 4");
        GTRecipe oc4 = m.createThreadedRecipe(recipe);
        h.assertTrue(oc4.duration == 12 || oc4.duration == 13,
                "overclock 4: 200 / 16 = 12.5 ticks expected, got " + oc4.duration);
        long eu4 = RecipeHelper.getRealEUt(oc4).getTotalEU();
        h.assertTrue(eu4 == 96 * 256, "overclock 4: EU x 256 expected (" + 96 * 256 + "), got " + eu4);
        m.stepSteamOverclock(false);
        h.assertTrue(m.getSteamOverclock() == 3, "[-] lowers the steam overclock");
        h.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamRecipeTierCapBronzeAndSteel(GameTestHelper h) {
        SteamRig rig = crusherWithShards(h, 1);
        var m = (AdjustableSteamParallelMachine) rig.controller;
        h.assertTrue(m.createThreadedRecipe(crushRecipe("mv", 120)) != null,
                "GTNL lets a bronze crusher run MV recipes");
        h.assertTrue(m.createThreadedRecipe(crushRecipe("hv", 480)) == null,
                "an HV recipe is above a bronze crusher's tier and must be refused");
        rig.toSteel();
        h.assertTrue(rig.form(), "crusher must form in steel: " + rig.error());
        h.assertTrue(m.createThreadedRecipe(crushRecipe("hv", 480)) != null, "a steel crusher runs HV recipes");
        h.assertTrue(m.createThreadedRecipe(crushRecipe("ev", 1920)) == null, "EV stays above a steel crusher");
        h.succeed();
    }

    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamMixerHvMode(GameTestHelper h) {
        SteamRig rig = new SteamRig(h, GTNAMachines.LARGE_STEAM_MIXER);
        rig.toSteel();
        h.assertTrue(rig.form(), "mixer must form in steel: " + rig.error());
        var m = (LargeSteamMixer) rig.controller;
        m.setHvMode(true);
        h.assertTrue(m.getRecipeTierLimit() == GTValues.HV, "HV mode: steel mixer runs HV recipes");
        h.assertTrue(near(m.getRecipeEuMultiplier(), 3), "HV mode: EU x (tier + 1) = 3");
        h.assertTrue(near(m.getRecipeDurationMultiplier(), 1 / 0.67 / 2 - 0.25), "HV mode: time - 0.25");
        h.assertTrue(m.getParallelCap() == 32, "HV mode: 32 parallels in steel");
        h.succeed();
    }

    /** An MV recipe really runs in a bronze crusher fed with steam: the output appears. */
    @GameTest(template = "empty_16", timeoutTicks = 200)
    public static void steamMvRecipeRunsInBronze(GameTestHelper h) {
        GTRecipe mv = GTRecipeTypes.MACERATOR_RECIPES.recipeBuilder(GTNACORE.id("steam_parity_mv_run"))
                .inputItems(Items.NAUTILUS_SHELL).outputItems(Items.PRISMARINE_SHARD).EUt(120).duration(40)
                .buildRawRecipe();
        GTNAGameTestUtils.stageWithRealRecipes(h, GTRecipeTypes.MACERATOR_RECIPES, mv);
        SteamRig rig = crusherWithShards(h, 0);
        rig.items(IO.IN).setStackInSlot(0, new ItemStack(Items.NAUTILUS_SHELL));
        var steam = rig.steamTank();
        h.assertTrue(steam != null, "crusher preview has no steam hatch");
        steam.setFluidInTank(0, GTMaterials.Steam.getFluid(16000));
        var inv = rig.items(IO.OUT);
        h.assertTrue(inv != null, "crusher preview has no output bus");
        var m = (SteamMultiMachineBase) rig.controller;
        m.getRecipeLogic().markLastRecipeDirty();
        h.succeedWhen(() -> {
            boolean found = false;
            for (int i = 0; i < inv.getSlots(); i++) found |= inv.getStackInSlot(i).is(Items.PRISMARINE_SHARD);
            h.assertTrue(found, "no prismarine shard yet (MV recipe in bronze, working=" +
                    m.getRecipeLogic().isWorking() + ")");
        });
    }

    /** Without the Steam Input Hatch the structure must not form. */
    @GameTest(template = "empty_16", timeoutTicks = 100)
    public static void steamNoSteamHatchDoesNotForm(GameTestHelper h) {
        SteamRig rig = new SteamRig(h, GTNAMachines.LARGE_STEAM_CRUSHER);
        boolean removed = false;
        for (BlockPos pos : rig.positions) {
            if (rig.machineAt(pos) instanceof FluidHatchPartMachine) {
                h.setBlock(pos, GTBlocks.CASING_BRONZE_BRICKS.get());
                removed = true;
            }
        }
        h.assertTrue(removed, "crusher preview has no steam hatch to remove");
        h.assertTrue(!rig.form(), "a large steam crusher without its Steam Input Hatch must not form");
        h.succeed();
    }
}

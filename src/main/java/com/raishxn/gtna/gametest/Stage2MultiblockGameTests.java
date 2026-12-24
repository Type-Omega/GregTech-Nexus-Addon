package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.api.machine.multiblock.GTNASubPatterns;

import java.util.List;

/**
 * // EN: Stage 2 (Waves 1-7) GameTests: 27 patterns/previews, 7 shifted subpatterns, and positive/negative formation.
 * // PT: GameTests da Etapa 2 (Ondas 1-7): 27 patterns/previews, 7 subpatterns deslocados e formação positiva/negativa.
 * // ZH: 第二阶段（第1-7波）GameTest：27个结构与预览、7个平移子结构及正/负向成型验证。
 */
@GameTestHolder(GTNACORE.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Stage2MultiblockGameTests {

    private static final List<String> STAGE2_IDS = List.of(
            "brick_kiln", "thermal_power_pump", "large_steam_solar_boiler",
            "generator_array", "industrial_slaughterhouse", "liquefaction_furnace",
            "primitive_distillation_tower", "component_assembler", "greenhouse",
            "reaction_furnace", "evaporation_plant",
            "desulfurizer", "fishing_ground", "large_pyrolyse_oven",
            "rocket_large_turbine", "vacuum_drying_furnace", "fuel_cell_generator",
            "industrial_flotation_cell", "isa_mill", "large_greenhouse",
            "supercritical_steam_turbine", "void_miner_steam_gate_aged",
            "large_incubator", "me_storage", "mega_alloy_blast_smelter",
            "nexus_molecular_forge", "analysis_and_research_center");

    private static final List<String> MODULE_HOSTS = List.of(
            "liquefaction_furnace", "component_assembler", "evaporation_plant",
            "reaction_furnace", "desulfurizer", "rocket_large_turbine",
            "supercritical_steam_turbine");

    private Stage2MultiblockGameTests() {}

    private static MultiblockMachineDefinition def(String id) {
        var m = GTRegistries.MACHINES.get(GTNACORE.id(id));
        if (!(m instanceof MultiblockMachineDefinition md)) {
            throw new IllegalStateException("Missing MultiblockMachineDefinition: gtna:" + id);
        }
        return md;
    }

    @GameTest(template = "empty_12", batch = "stage2", timeoutTicks = 40)
    public static void stage2_all_27_patterns_and_previews_load(GameTestHelper h) {
        for (String id : STAGE2_IDS) {
            var d = def(id);
            h.assertTrue(d.getPatternFactory().get() != null, id + " pattern must not be null");
            h.assertTrue(!d.getMatchingShapes().isEmpty(), id + " must expose at least one shapeInfo preview");
        }
        h.succeed();
    }

    @GameTest(template = "empty_12", batch = "stage2", timeoutTicks = 40)
    public static void stage2_all_7_shifted_subpatterns_build(GameTestHelper h) {
        for (String id : MODULE_HOSTS) {
            var d = def(id);
            var subs = GTNASubPatterns.get(d);
            h.assertTrue(!subs.isEmpty(), id + " must have at least one registered subpattern");
            if ("component_assembler".equals(id)) {
                h.assertTrue(subs.size() >= 2, "component_assembler must keep both shifted subpatterns");
            }
        }
        h.succeed();
    }

    private static void checkFormationBatch(GameTestHelper h, List<String> ids) {
        for (String id : ids) {
            var d = def(id);
            var shapes = d.getMatchingShapes();
            h.assertTrue(!shapes.isEmpty(), id + " has no matching shape");
            BlockInfo[][][] blocks = shapes.get(0).getBlocks();
            int ox = 2, oy = 2, oz = 2;
            BlockPos ctrlPos = null;
            BlockPos breakPos = null;
            for (int x = 0; x < blocks.length; x++) {
                for (int y = 0; y < blocks[x].length; y++) {
                    for (int z = 0; z < blocks[x][y].length; z++) {
                        BlockInfo info = blocks[x][y][z];
                        BlockPos pos = new BlockPos(ox + x, oy + y, oz + z);
                        if (info == null || info.getBlockState().isAir()) {
                            h.setBlock(pos, Blocks.AIR.defaultBlockState());
                        } else {
                            h.setBlock(pos, info.getBlockState());
                            if (info.getBlockState().is(d.getBlock())) {
                                ctrlPos = pos;
                            } else if (breakPos == null && !info.getBlockState().hasBlockEntity()) {
                                breakPos = pos;
                            }
                        }
                    }
                }
            }
            h.assertTrue(ctrlPos != null, id + " controller not found in shapeInfo");
            MetaMachine mm = MetaMachine.getMachine(h.getLevel(), h.absolutePos(ctrlPos));
            h.assertTrue(mm instanceof IMultiController, id + " controller BE missing");
            IMultiController ctrl = (IMultiController) mm;
            boolean formed = ctrl.checkPattern();
            var err = ctrl.getMultiblockState().error;
            var errPos = ctrl.getMultiblockState().getPos();
            var actual = errPos != null ? h.getLevel().getBlockState(errPos) : Blocks.AIR.defaultBlockState();
            h.assertTrue(formed, id + " failed at " + errPos + " actual=" + actual.getBlock() +
                    " ctrl=" + h.absolutePos(ctrlPos) + " facing=" + ctrl.self().getFrontFacing() +
                    " error=" + (err != null ? err.getErrorInfo().getString() : "null"));
            if (breakPos != null) {
                h.setBlock(breakPos, Blocks.AIR.defaultBlockState());
                h.assertTrue(!ctrl.checkPatternWithLock(),
                        id + " must fail formation when a structural block is removed");
            }
            // Clear region for next machine
            for (int x = 0; x < blocks.length; x++) {
                for (int y = 0; y < blocks[x].length; y++) {
                    for (int z = 0; z < blocks[x][y].length; z++) {
                        h.setBlock(new BlockPos(ox + x, oy + y, oz + z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty_48", batch = "stage2", timeoutTicks = 120)
    public static void stage2_formation_batch_1_waves_1_to_3(GameTestHelper h) {
        checkFormationBatch(h, STAGE2_IDS.subList(0, 9));
    }

    @GameTest(template = "empty_48", batch = "stage2", timeoutTicks = 120)
    public static void stage2_formation_batch_2_waves_3_to_6(GameTestHelper h) {
        checkFormationBatch(h, STAGE2_IDS.subList(9, 18));
    }

    @GameTest(template = "empty_48", batch = "stage2", timeoutTicks = 120)
    public static void stage2_formation_batch_3_waves_6_to_7(GameTestHelper h) {
        checkFormationBatch(h, STAGE2_IDS.subList(18, 27));
    }
}

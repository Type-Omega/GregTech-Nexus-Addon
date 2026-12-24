package com.raishxn.gtna.common.data.structure;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.IMachineBlock;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.raishxn.gtna.common.data.GTNABlocks;
import com.raishxn.gtna.common.machine.multiMachineBase.SteamMultiMachineBase;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.gregtechceu.gtceu.api.pattern.Predicates.abilities;
import static com.gregtechceu.gtceu.api.pattern.Predicates.any;
import static com.gregtechceu.gtceu.api.pattern.Predicates.blocks;
import static com.gregtechceu.gtceu.api.pattern.Predicates.controller;

/**
 * // EN: Loader for the 17 approved Stage 1 (Lotes 1-4) GTNA multiblock JSON grids and JEI/EMI previews.
 * // PT: Carregador das 17 grades JSON aprovadas da Etapa 1 (Lotes 1-4) no GTNA e previews JEI/EMI.
 * // ZH: GTNA 第一阶段（第1-4批）17个已批准多方块 JSON 结构网格加载器与 JEI/EMI 预览生成器。
 */
public final class Stage1Structure {

    public record PortSpec(int[] pos, String face, String role) {}

    public record Grid(String name, String[][] aisles, int nx, int ny, int nz,
                       Map<Character, String> legend, Map<String, PortSpec> portsByRole,
                       PortSpec controllerPort) {}

    private static final Map<String, Grid> CACHE = new ConcurrentHashMap<>();
    private static final Block TREATED_WOOD = BuiltInRegistries.BLOCK
            .getOptional(new ResourceLocation("gtceu", "treated_wood_planks"))
            .orElse(Blocks.OAK_PLANKS);

    private Stage1Structure() {}

    public static Grid load(String name) {
        return CACHE.computeIfAbsent(name, Stage1Structure::read);
    }

    private static Grid read(String name) {
        String path = "/data/gtna/multiblock/stage1/" + name + ".json";
        try (var stream = Stage1Structure.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing Stage 1 grid: " + path);
            JsonObject json = new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8),
                    JsonObject.class);
            var yzx = json.getAsJsonArray("camadas_y_z_x");
            int ny = yzx.size();
            int nz = yzx.get(0).getAsJsonArray().size();
            int nx = yzx.get(0).getAsJsonArray().get(0).getAsString().length();
            String[][] aisles = new String[nz][ny];
            for (int y = 0; y < ny; y++) {
                var zx = yzx.get(y).getAsJsonArray();
                for (int z = 0; z < nz; z++) {
                    aisles[z][y] = zx.get(z).getAsString();
                }
            }
            Map<Character, String> legend = new HashMap<>();
            for (var e : json.getAsJsonObject("legenda").entrySet()) {
                legend.put(e.getKey().charAt(0), e.getValue().getAsString());
            }
            Map<String, PortSpec> ports = new HashMap<>();
            PortSpec ctrl = null;
            for (var el : json.getAsJsonArray("ports")) {
                var obj = el.getAsJsonObject();
                var p = obj.getAsJsonArray("pos");
                var spec = new PortSpec(
                        new int[] { p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt() },
                        obj.get("face").getAsString(),
                        obj.get("role").getAsString());
                ports.put(spec.role(), spec);
                if ("C".equals(spec.role())) ctrl = spec;
            }
            return new Grid(name, aisles, nx, ny, nz, Map.copyOf(legend), Map.copyOf(ports), ctrl);
        } catch (IOException e) {
            throw new UncheckedIOException(path, e);
        }
    }

    private static Direction facingOf(String face) {
        return switch (face) {
            case "N" -> Direction.NORTH;
            case "S" -> Direction.SOUTH;
            case "E" -> Direction.EAST;
            case "W" -> Direction.WEST;
            case "U" -> Direction.UP;
            case "D" -> Direction.DOWN;
            default -> Direction.NORTH;
        };
    }

    /**
     * Pattern builder for the 14 standard Large Steam multiblocks (Lotes 1, 2, and 3 except Storage Tank).
     */
    public static BlockPattern steamPattern(String name, MultiblockMachineDefinition def) {
        Grid g = load(name);
        var b = FactoryBlockPattern.start(RelativeDirection.LEFT, RelativeDirection.UP, RelativeDirection.BACK);
        for (String[] aisle : g.aisles()) b.aisle(aisle);
        TraceabilityPredicate casing = SteamMultiMachineBase.machineCasing()
                .or(abilities(PartAbility.STEAM_IMPORT_ITEMS).setPreviewCount(1))
                .or(abilities(PartAbility.STEAM_EXPORT_ITEMS).setPreviewCount(1))
                .or(abilities(PartAbility.STEAM).setExactLimit(1));
        b.where('C', controller(blocks(def.getBlock())));
        for (var e : g.legend().entrySet()) {
            char s = e.getKey();
            if (s == 'C') continue;
            switch (e.getValue()) {
                case "gtceu:steam_machine_casing",
                        "gtceu:steam_input_bus",
                        "gtceu:steam_output_bus",
                        "gtceu:steam_input_hatch" -> b.where(s, casing);
                case "gtna:industrial_steam_casing" -> b.where(s, blocks(GTNABlocks.INDUSTRIAL_STEAM_CASING.get()));
                case "gtna:iron_reinforced_wood" -> b.where(s, blocks(GTNABlocks.IRON_REINFORCED_WOOD.get()));
                case "gtceu:treated_wood_planks" -> b.where(s, blocks(TREATED_WOOD));
                case "gtceu:bronze_gearbox" -> b.where(s, SteamMultiMachineBase.gearboxCasing());
                case "gtceu:bronze_pipe_casing" -> b.where(s, SteamMultiMachineBase.pipeCasing());
                case "gtceu:bronze_firebox_casing" -> b.where(s, blocks(GTBlocks.FIREBOX_BRONZE.get()));
                case "gtna:steam_assembly_block" -> b.where(s, blocks(GTNABlocks.STEAM_ASSEMBLY_BLOCK.get()));
                default -> throw new IllegalArgumentException(
                        "Unsupported steam symbol '" + s + "' -> " + e.getValue() + " in " + name);
            }
        }
        return b.where('.', any()).build();
    }

    /**
     * Pattern builder for gtna:large_steam_storage_tank using the approved craftable gtna:industrial_steam_casing.
     */
    public static BlockPattern storageTankPattern(MultiblockMachineDefinition def) {
        Grid g = load("storage_tank");
        var b = FactoryBlockPattern.start(RelativeDirection.LEFT, RelativeDirection.UP, RelativeDirection.BACK);
        for (String[] aisle : g.aisles()) b.aisle(aisle);
        TraceabilityPredicate tankCasing = blocks(GTNABlocks.INDUSTRIAL_STEAM_CASING.get())
                .or(blocks(GTMultiMachines.STEEL_TANK_VALVE.get()).setMaxGlobalLimited(2));
        return b.where('C', controller(blocks(def.getBlock())))
                .where('A', tankCasing)
                .where('T', tankCasing)
                .where('B', blocks(GTBlocks.CASING_BRONZE_BRICKS.get()))
                .where('D', blocks(GTNABlocks.IRON_REINFORCED_WOOD.get()))
                .where('P', blocks(GTBlocks.CASING_BRONZE_PIPE.get()))
                .where('W', blocks(TREATED_WOOD))
                .where('.', any())
                .build();
    }

    /**
     * Pattern builder for gtna:universal_factory (Lote 4 R2, 11x6x5).
     */
    public static BlockPattern universalFactoryPattern(MultiblockMachineDefinition def,
                                                       TraceabilityPredicate universalCasing) {
        Grid g = load("universal_factory");
        var b = FactoryBlockPattern.start(RelativeDirection.LEFT, RelativeDirection.UP, RelativeDirection.BACK);
        for (String[] aisle : g.aisles()) b.aisle(aisle);
        return b.where('C', controller(blocks(def.getBlock())))
                .where('U', universalCasing)
                .where('I', universalCasing)
                .where('O', universalCasing)
                .where('L', universalCasing)
                .where('Q', universalCasing)
                .where('E', universalCasing)
                .where('M', universalCasing)
                .where('A', blocks(GTBlocks.YELLOW_STRIPES_BLOCK_A.get()))
                .where('B', blocks(GTBlocks.CASING_ALUMINIUM_FROSTPROOF.get()))
                .where('D', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                .where('V', blocks(GTBlocks.CASING_TEMPERED_GLASS.get()))
                .where('R', blocks(ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.Steel)))
                .where('.', any())
                .build();
    }

    /**
     * Pattern builder for gtna:lava_furnace (Lote 4 R2, 5x7x4).
     */
    public static BlockPattern lavaFurnacePattern(MultiblockMachineDefinition def) {
        Grid g = load("lava_furnace");
        var b = FactoryBlockPattern.start(RelativeDirection.LEFT, RelativeDirection.UP, RelativeDirection.BACK);
        for (String[] aisle : g.aisles()) b.aisle(aisle);
        TraceabilityPredicate bronze = blocks(GTBlocks.CASING_BRONZE_BRICKS.get())
                .setMinGlobalLimited(6)
                .or(Predicates.autoAbilities(def.getRecipeTypes()));
        return b.where('C', controller(blocks(def.getBlock())))
                .where('B', bronze)
                .where('I', bronze)
                .where('Q', bronze)
                .where('E', bronze)
                .where('F', blocks(GTBlocks.FIREBOX_BRONZE.get()))
                .where('M', abilities(PartAbility.MUFFLER))
                .where('A', blocks(GTBlocks.YELLOW_STRIPES_BLOCK_A.get()))
                .where('D', blocks(GTBlocks.CASING_STEEL_SOLID.get()))
                .where('P', blocks(GTBlocks.CASING_STEEL_PIPE.get()))
                .where('.', any())
                .build();
    }

    public static MultiblockShapeInfo preview(String name, MultiblockMachineDefinition def) {
        Grid g = load(name);
        var info = new BlockInfo[g.nx()][g.ny()][g.nz()];
        for (int z = 0; z < g.nz(); z++) {
            for (int y = 0; y < g.ny(); y++) {
                String row = g.aisles()[z][y];
                for (int x = 0; x < g.nx(); x++) {
                    int px = g.nx() - 1 - x;
                    char c = row.charAt(x);
                    if (c == '.') {
                        info[px][y][z] = BlockInfo.EMPTY;
                        continue;
                    }
                    String blockId = g.legend().get(c);
                    if (c == 'C') {
                        info[px][y][z] = oriented(def, g.portsByRole().get("C"));
                    } else if (isPartSymbol(blockId)) {
                        MachineDefinition part = resolvePart(blockId);
                        info[px][y][z] = oriented(part, g.portsByRole().get(String.valueOf(c)));
                    } else {
                        Block block = resolveBlock(blockId);
                        info[px][y][z] = BlockInfo.fromBlockState(block.defaultBlockState());
                    }
                }
            }
        }
        return new MultiblockShapeInfo(info);
    }

    private static BlockInfo oriented(MachineDefinition part, PortSpec spec) {
        var block = (IMachineBlock) part.getBlock();
        Direction dir = spec != null ? facingOf(spec.face()) : Direction.NORTH;
        return BlockInfo.fromBlockState(block.self().defaultBlockState().setValue(
                block.getRotationState().property, dir));
    }

    private static boolean isPartSymbol(String blockId) {
        return switch (blockId) {
            case "gtceu:steam_input_bus",
                    "gtceu:steam_output_bus",
                    "gtceu:steam_input_hatch",
                    "gtceu:steel_tank_valve",
                    "gtceu:lv_input_bus",
                    "gtceu:lv_output_hatch",
                    "gtceu:lv_energy_input_hatch",
                    "gtceu:lv_muffler_hatch",
                    "gtceu:mv_input_bus",
                    "gtceu:mv_output_bus",
                    "gtceu:mv_input_hatch",
                    "gtceu:mv_output_hatch",
                    "gtceu:mv_energy_input_hatch",
                    "gtceu:maintenance_hatch" -> true;
            default -> false;
        };
    }

    private static MachineDefinition resolvePart(String blockId) {
        return switch (blockId) {
            case "gtceu:steam_input_bus" -> GTMachines.STEAM_IMPORT_BUS;
            case "gtceu:steam_output_bus" -> GTMachines.STEAM_EXPORT_BUS;
            case "gtceu:steam_input_hatch" -> GTMachines.STEAM_HATCH;
            case "gtceu:steel_tank_valve" -> GTMultiMachines.STEEL_TANK_VALVE;
            case "gtceu:lv_input_bus" -> GTMachines.ITEM_IMPORT_BUS[GTValues.LV];
            case "gtceu:lv_output_hatch" -> GTMachines.FLUID_EXPORT_HATCH[GTValues.LV];
            case "gtceu:lv_energy_input_hatch" -> GTMachines.ENERGY_INPUT_HATCH[GTValues.LV];
            case "gtceu:lv_muffler_hatch" -> GTMachines.MUFFLER_HATCH[GTValues.LV];
            case "gtceu:mv_input_bus" -> GTMachines.ITEM_IMPORT_BUS[GTValues.MV];
            case "gtceu:mv_output_bus" -> GTMachines.ITEM_EXPORT_BUS[GTValues.MV];
            case "gtceu:mv_input_hatch" -> GTMachines.FLUID_IMPORT_HATCH[GTValues.MV];
            case "gtceu:mv_output_hatch" -> GTMachines.FLUID_EXPORT_HATCH[GTValues.MV];
            case "gtceu:mv_energy_input_hatch" -> GTMachines.ENERGY_INPUT_HATCH[GTValues.MV];
            case "gtceu:maintenance_hatch" -> GTMachines.MAINTENANCE_HATCH;
            default -> throw new IllegalArgumentException("Unknown Stage 1 part: " + blockId);
        };
    }

    private static Block resolveBlock(String blockId) {
        return switch (blockId) {
            case "gtceu:steam_machine_casing" -> GTBlocks.CASING_BRONZE_BRICKS.get();
            case "gtceu:bronze_gearbox" -> GTBlocks.CASING_BRONZE_GEARBOX.get();
            case "gtceu:bronze_pipe_casing" -> GTBlocks.CASING_BRONZE_PIPE.get();
            case "gtceu:bronze_firebox_casing" -> GTBlocks.FIREBOX_BRONZE.get();
            case "gtceu:treated_wood_planks" -> TREATED_WOOD;
            case "gtna:industrial_steam_casing" -> GTNABlocks.INDUSTRIAL_STEAM_CASING.get();
            case "gtna:iron_reinforced_wood" -> GTNABlocks.IRON_REINFORCED_WOOD.get();
            case "gtna:steam_assembly_block" -> GTNABlocks.STEAM_ASSEMBLY_BLOCK.get();
            case "gtna:universal_factory_casing" -> GTNABlocks.UNIVERSAL_FACTORY_CASING.get();
            case "gtceu:frostproof_machine_casing" -> GTBlocks.CASING_ALUMINIUM_FROSTPROOF.get();
            case "gtceu:solid_machine_casing" -> GTBlocks.CASING_STEEL_SOLID.get();
            case "gtceu:yellow_stripes_block_a" -> GTBlocks.YELLOW_STRIPES_BLOCK_A.get();
            case "gtceu:steel_pipe_casing" -> GTBlocks.CASING_STEEL_PIPE.get();
            case "gtceu:tempered_glass" -> GTBlocks.CASING_TEMPERED_GLASS.get();
            case "gtceu:steel_frame" -> ChemicalHelper.getBlock(TagPrefix.frameGt, GTMaterials.Steel);
            default -> throw new IllegalArgumentException("Unknown Stage 1 block: " + blockId);
        };
    }
}

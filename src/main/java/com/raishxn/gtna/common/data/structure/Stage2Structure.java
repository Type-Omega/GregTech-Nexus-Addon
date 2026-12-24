package com.raishxn.gtna.common.data.structure;

import com.gregtechceu.gtceu.api.block.IMachineBlock;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.MultiblockShapeInfo;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;

import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.gregtechceu.gtceu.api.pattern.Predicates.any;
import static com.gregtechceu.gtceu.api.pattern.Predicates.blocks;
import static com.gregtechceu.gtceu.api.pattern.Predicates.controller;

/**
 * // EN: Loader for the 27 approved Stage 2 (Waves 1-7) GTNA multiblock JSON grids and JEI/EMI previews (D-568).
 * // PT: Carregador das 27 grades JSON aprovadas da Etapa 2 (Ondas 1-7) no GTNA e previews JEI/EMI (D-568).
 * // ZH: GTNA 第二阶段（第1-7波）27个已批准多方块 JSON 结构网格加载器与 JEI/EMI 预览生成器（D-568）。
 */
public final class Stage2Structure {

    public record PortSpec(int[] pos, String face, String role) {}

    public record Grid(String name, String[][] aisles, int nx, int ny, int nz,
                       Map<Character, String> legend, Map<String, PortSpec> portsByRole,
                       PortSpec controllerPort) {}

    private static final Map<String, Grid> CACHE = new ConcurrentHashMap<>();

    private Stage2Structure() {}

    public static Grid load(String name) {
        return CACHE.computeIfAbsent(name, Stage2Structure::read);
    }

    private static Grid read(String name) {
        String path = "/data/gtna/multiblock/stage2/" + name + ".json";
        try (var stream = Stage2Structure.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing Stage 2 grid: " + path);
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
                if (e.getValue().isJsonPrimitive()) {
                    legend.put(e.getKey().charAt(0), e.getValue().getAsString());
                } else if (e.getValue().isJsonObject()) {
                    var obj = e.getValue().getAsJsonObject();
                    String id = obj.has("block") ? obj.get("block").getAsString()
                            : obj.has("id") ? obj.get("id").getAsString() : "minecraft:air";
                    legend.put(e.getKey().charAt(0), id);
                }
            }
            Map<String, PortSpec> ports = new HashMap<>();
            PortSpec ctrl = null;
            if (json.has("ports")) {
                for (var el : json.getAsJsonArray("ports")) {
                    var obj = el.getAsJsonObject();
                    var p = obj.getAsJsonArray("pos");
                    String sym = obj.has("symbol") ? obj.get("symbol").getAsString()
                            : obj.has("role") ? obj.get("role").getAsString() : "?";
                    var spec = new PortSpec(
                            new int[] { p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt() },
                            obj.has("face") ? obj.get("face").getAsString() : "N",
                            sym);
                    ports.put(sym, spec);
                    if ("C".equals(sym) || "@".equals(sym)) ctrl = spec;
                }
            }
            return new Grid(name, aisles, nx, ny, nz, Map.copyOf(legend), Map.copyOf(ports), ctrl);
        } catch (IOException e) {
            throw new UncheckedIOException(path, e);
        }
    }

    public static Block resolveBlock(String id) {
        if (id == null || id.isEmpty() || "minecraft:air".equals(id)) return Blocks.AIR;
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(id)).orElse(Blocks.AIR);
    }

    private static Direction facingOf(String face) {
        return switch (face) {
            case "S" -> Direction.SOUTH;
            case "E" -> Direction.EAST;
            case "W" -> Direction.WEST;
            case "U" -> Direction.UP;
            case "D" -> Direction.DOWN;
            default -> Direction.NORTH;
        };
    }

    /**
     * Convenience overload that auto-detects controller symbol, heating coils, component assembly tier casings,
     * and standard hatches/abilities from the approved JSON legend.
     */
    public static BlockPattern pattern(String name, MultiblockMachineDefinition def) {
        Grid g = load(name);
        char ctrlSym = 'C';
        String ctrlId = "gtna:" + name;
        for (var e : g.legend().entrySet()) {
            if (ctrlId.equals(e.getValue())) {
                ctrlSym = e.getKey();
                break;
            }
        }
        var b = FactoryBlockPattern.start(RelativeDirection.RIGHT, RelativeDirection.UP, RelativeDirection.BACK);
        for (String[] aisle : g.aisles()) b.aisle(aisle);
        b.where(ctrlSym, controller(blocks(def.getBlock())));
        for (var e : g.legend().entrySet()) {
            char s = e.getKey();
            if (s == ctrlSym) continue;
            String id = e.getValue();
            if (id.contains("_coil_block")) {
                b.where(s, Predicates.heatingCoils());
            } else if ("gtna:component_assembly_casing_mv".equals(id)) {
                b.where(s, com.raishxn.gtna.common.data.GTNAMachines3.componentAssemblyTierCasings());
            } else if (id.contains("_muffler_hatch")) {
                b.where(s, Predicates.abilities(com.gregtechceu.gtceu.api.machine.multiblock.PartAbility.MUFFLER));
            } else if (id.contains("_rotor_holder")) {
                b.where(s, Predicates.abilities(com.gregtechceu.gtceu.api.machine.multiblock.PartAbility.ROTOR_HOLDER));
            } else if ("gtceu:maintenance_hatch".equals(id)) {
                b.where(s, Predicates.abilities(com.gregtechceu.gtceu.api.machine.multiblock.PartAbility.MAINTENANCE));
            } else if (id.contains("computation_receiver_hatch")) {
                b.where(s, Predicates.abilities(
                        com.gregtechceu.gtceu.api.machine.multiblock.PartAbility.COMPUTATION_DATA_RECEPTION));
            } else if (isHatchId(id)) {
                b.where(s, Predicates.autoAbilities(def.getRecipeTypes())
                        .or(Predicates.autoAbilities(true, false, false))
                        .or(blocks(resolveBlock(id))));
            } else if ("minecraft:air".equals(id)) {
                b.where(s, Predicates.air());
            } else {
                Block blk = resolveBlock(id);
                b.where(s, blk == Blocks.AIR ? any() : blocks(blk));
            }
        }
        return b.where('.', any()).where(' ', any()).build();
    }

    /**
     * Generic builder for any Stage 2 approved grid with optional casing predicate override.
     */
    public static BlockPattern pattern(String name, MultiblockMachineDefinition def,
                                       char controllerSymbol,
                                       TraceabilityPredicate casingOverride,
                                       Map<Character, TraceabilityPredicate> extras) {
        Grid g = load(name);
        var b = FactoryBlockPattern.start(RelativeDirection.RIGHT, RelativeDirection.UP, RelativeDirection.BACK);
        for (String[] aisle : g.aisles()) b.aisle(aisle);
        b.where(controllerSymbol, controller(blocks(def.getBlock())));
        for (var e : g.legend().entrySet()) {
            char s = e.getKey();
            if (s == controllerSymbol) continue;
            if (extras != null && extras.containsKey(s)) {
                b.where(s, extras.get(s));
                continue;
            }
            String id = e.getValue();
            if (isHatchId(id) && casingOverride != null) {
                b.where(s, casingOverride);
            } else if ("minecraft:air".equals(id)) {
                b.where(s, Predicates.air());
            } else {
                Block blk = resolveBlock(id);
                b.where(s, blk == Blocks.AIR ? any() : blocks(blk));
            }
        }
        return b.where('.', any()).where(' ', any()).build();
    }

    public static BlockPattern solarBoilerPattern(MultiblockMachineDefinition def,
                                                  TraceabilityPredicate casing,
                                                  Block solarCell) {
        Grid g = load("large_steam_solar_boiler");
        var b = FactoryBlockPattern.start(RelativeDirection.RIGHT, RelativeDirection.UP, RelativeDirection.BACK);
        for (String[] aisle : g.aisles()) b.aisle(aisle);
        b.where('C', controller(blocks(def.getBlock())));
        for (var e : g.legend().entrySet()) {
            char s = e.getKey();
            if (s == 'C') continue;
            String id = e.getValue();
            if ("gtna:solar_boiling_cell".equals(id)) {
                b.where(s, blocks(solarCell));
            } else if (isHatchId(id)) {
                b.where(s, casing);
            } else {
                Block blk = resolveBlock(id);
                b.where(s, blk == Blocks.AIR ? any() : blocks(blk));
            }
        }
        return b.where('.', any()).where(' ', any()).build();
    }

    public static MultiblockShapeInfo preview(String name, MultiblockMachineDefinition def) {
        Grid g = load(name);
        var info = new BlockInfo[g.nx()][g.ny()][g.nz()];
        for (int z = 0; z < g.nz(); z++) {
            for (int y = 0; y < g.ny(); y++) {
                String row = g.aisles()[z][y];
                for (int x = 0; x < g.nx(); x++) {
                    int px = x;
                    char c = row.charAt(x);
                    if (c == '.' || c == ' ') {
                        info[px][y][z] = BlockInfo.EMPTY;
                        continue;
                    }
                    String id = g.legend().get(c);
                    Block blk = resolveBlock(id);
                    if (blk instanceof IMachineBlock mb) {
                        var spec = g.portsByRole().get(String.valueOf(c));
                        Direction dir = spec != null ? facingOf(spec.face()) : Direction.NORTH;
                        var state = mb.self().defaultBlockState();
                        if (mb.getRotationState().property != null && state.hasProperty(mb.getRotationState().property)) {
                            state = state.setValue(mb.getRotationState().property, dir);
                        }
                        info[px][y][z] = BlockInfo.fromBlockState(state);
                    } else {
                        info[px][y][z] = BlockInfo.fromBlockState(blk.defaultBlockState());
                    }
                }
            }
        }
        return new MultiblockShapeInfo(info);
    }

    private static boolean isHatchId(String id) {
        return id != null && (id.contains("_hatch") || id.contains("_bus") || id.contains("_muffler") ||
                id.contains("maintenance_hatch") || id.contains("rotor_holder"));
    }
}

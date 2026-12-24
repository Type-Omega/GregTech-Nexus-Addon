package com.raishxn.gtna.client.renderer.machine.stage1;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.raishxn.gtna.GTNACORE;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * // EN: Four-layer Wavefront OBJ + manifest loader for Stage 1 (Lotes 1-4) GTNA multiblocks.
 * // PT: Carregador Wavefront OBJ de 4 camadas + manifest para multiblocos da Etapa 1 (Lotes 1-4) no GTNA.
 * // ZH: GTNA 第一阶段（第1-4批）多方块四层 Wavefront OBJ 与 manifest 加载器。
 */
public final class Stage1MeshSet {

    public enum Layer {
        SOLID("solid.obj"),
        OPAQUE_EMISSIVE("opaque_emissive.obj"),
        TRANSPARENT("transparent.obj"),
        ADDITIVE("additive.obj");

        final String file;

        Layer(String file) {
            this.file = file;
        }
    }

    public record AnimGroup(String name, String type, int axis, float[] pivot, float turns, float stroke) {}

    public record Batch(String object, String material, float[] verts) {}

    private static final Map<String, Stage1MeshSet> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, ResourceLocation> TEX_CACHE = new ConcurrentHashMap<>();

    public final String name;
    public final Map<Layer, List<Batch>> layers = new HashMap<>();
    public final Map<String, AnimGroup> groups = new HashMap<>();

    private Stage1MeshSet(String name) {
        this.name = name;
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        loadManifest(rm);
        for (Layer layer : Layer.values()) {
            layers.put(layer, loadObj(rm, layer));
        }
    }

    public static Stage1MeshSet get(String name) {
        return CACHE.computeIfAbsent(name, Stage1MeshSet::new);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    public static ResourceLocation materialTexture(String material) {
        return TEX_CACHE.computeIfAbsent(material, m -> {
            String base = switch (m) {
                case "molten_metal" -> "molten_base.png";
                case "tank_blue", "fluid_blue", "glass" -> "glass_base.png";
                case "tank_vapor", "stack_vapor", "steam" -> "steam_base.png";
                case "stack_core", "steam_core" -> "steam_core_base.png";
                case "cabin_emit", "cabin_glow", "signal" -> "signal_base.png";
                default -> m + "_base.png";
            };
            return GTNACORE.id("textures/multiblock/kit/" + base);
        });
    }

    public static boolean isPermanentTransparent(String objectName) {
        String lower = objectName.toLowerCase();
        return lower.contains("lens") || lower.contains("glass") || lower.contains("window") ||
                lower.contains("fluid") || lower.contains("level") || lower.contains("bath");
    }

    public void drawBatch(Batch batch, PoseStack.Pose pose, VertexConsumer out,
                          int packedLight, int packedOverlay, float r, float g, float b, float a) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float[] v = batch.verts();
        Vector3f pos = new Vector3f();
        Vector3f nrm = new Vector3f();
        for (int i = 0; i < v.length; i += 24) {
            for (int k = 0; k < 3; k++) {
                int o = i + k * 8;
                pos.set(v[o], v[o + 1], v[o + 2]).mulPosition(m);
                nrm.set(v[o + 5], v[o + 6], v[o + 7]).mul(n).normalize();
                out.vertex(pos.x, pos.y, pos.z)
                        .color(r, g, b, a)
                        .uv(v[o + 3], v[o + 4])
                        .overlayCoords(packedOverlay)
                        .uv2(packedLight)
                        .normal(nrm.x, nrm.y, nrm.z)
                        .endVertex();
            }
            // Degenerate 4th vertex to satisfy Minecraft's entity quad format.
            int o = i + 16;
            pos.set(v[o], v[o + 1], v[o + 2]).mulPosition(m);
            nrm.set(v[o + 5], v[o + 6], v[o + 7]).mul(n).normalize();
            out.vertex(pos.x, pos.y, pos.z)
                    .color(r, g, b, a)
                    .uv(v[o + 3], v[o + 4])
                    .overlayCoords(packedOverlay)
                    .uv2(packedLight)
                    .normal(nrm.x, nrm.y, nrm.z)
                    .endVertex();
        }
    }

    private void loadManifest(ResourceManager rm) {
        var loc = GTNACORE.id("models/multiblock/" + name + "/manifest.json");
        var opt = rm.getResource(loc);
        if (opt.isEmpty()) return;
        try (var reader = new BufferedReader(new InputStreamReader(opt.get().open(), StandardCharsets.UTF_8))) {
            JsonObject json = new Gson().fromJson(reader, JsonObject.class);
            if (!json.has("groups")) return;
            for (var e : json.getAsJsonObject("groups").entrySet()) {
                JsonObject g = e.getValue().getAsJsonObject();
                String type = g.has("type") ? g.get("type").getAsString() : "rotation";
                int axis = g.has("axis") ? g.get("axis").getAsInt() : 0;
                float[] pivot = { 0, 0, 0 };
                if (g.has("pivot")) {
                    var arr = g.getAsJsonArray("pivot");
                    for (int i = 0; i < 3; i++) pivot[i] = arr.get(i).getAsFloat();
                }
                float turns = g.has("turns") ? g.get("turns").getAsFloat() : 1f;
                float stroke = g.has("stroke") ? g.get("stroke").getAsFloat() : 0f;
                groups.put(e.getKey(), new AnimGroup(e.getKey(), type, axis, pivot, turns, stroke));
            }
        } catch (Exception e) {
            GTNACORE.LOGGER.warn("Failed to read Stage 1 manifest for {}: {}", name, e.getMessage());
        }
    }

    private List<Batch> loadObj(ResourceManager rm, Layer layer) {
        var loc = GTNACORE.id("models/multiblock/" + name + "/" + layer.file);
        var opt = rm.getResource(loc);
        if (opt.isEmpty()) return List.of();
        List<float[]> positions = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        Map<String, List<Float>> buckets = new HashMap<>();
        String currentObj = "default";
        String currentMat = "bronze_cast";
        try (var reader = new BufferedReader(new InputStreamReader(opt.get().open(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "o", "g" -> {
                        if (parts.length >= 2) currentObj = parts[1];
                    }
                    case "usemtl" -> {
                        if (parts.length >= 2) currentMat = parts[1];
                    }
                    case "v" -> {
                        if (parts.length >= 4)
                            positions.add(new float[] { Float.parseFloat(parts[1]), Float.parseFloat(parts[2]),
                                    Float.parseFloat(parts[3]) });
                    }
                    case "vt" -> {
                        if (parts.length >= 3)
                            uvs.add(new float[] { Float.parseFloat(parts[1]), 1f - Float.parseFloat(parts[2]) });
                    }
                    case "vn" -> {
                        if (parts.length >= 4)
                            normals.add(new float[] { Float.parseFloat(parts[1]), Float.parseFloat(parts[2]),
                                    Float.parseFloat(parts[3]) });
                    }
                    case "f" -> {
                        if (parts.length < 4) break;
                        String key = currentObj + "\0" + currentMat;
                        var out = buckets.computeIfAbsent(key, k -> new ArrayList<>());
                        int count = parts.length - 1;
                        for (int i = 1; i + 1 < count; i++) {
                            emitVert(out, parts[1], positions, uvs, normals);
                            emitVert(out, parts[i + 1], positions, uvs, normals);
                            emitVert(out, parts[i + 2], positions, uvs, normals);
                        }
                    }
                    default -> {}
                }
            }
        } catch (Exception e) {
            GTNACORE.LOGGER.warn("Failed to read Stage 1 OBJ {} for {}: {}", layer.file, name, e.getMessage());
            return List.of();
        }
        List<Batch> result = new ArrayList<>();
        for (var e : buckets.entrySet()) {
            String[] om = e.getKey().split("\0", 2);
            List<Float> list = e.getValue();
            if (list.isEmpty()) continue;
            float[] arr = new float[list.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = list.get(i);
            result.add(new Batch(om[0], om[1], arr));
        }
        return result;
    }

    private static void emitVert(List<Float> out, String token,
                                 List<float[]> pos, List<float[]> uv, List<float[]> nrm) {
        String[] idx = token.split("/");
        int pi = parseIndex(idx[0], pos.size());
        int ti = idx.length > 1 && !idx[1].isEmpty() ? parseIndex(idx[1], uv.size()) : -1;
        int ni = idx.length > 2 && !idx[2].isEmpty() ? parseIndex(idx[2], nrm.size()) : -1;
        float[] p = pi >= 0 && pi < pos.size() ? pos.get(pi) : new float[] { 0, 0, 0 };
        float[] t = ti >= 0 && ti < uv.size() ? uv.get(ti) : new float[] { 0.5f, 0.5f };
        float[] n = ni >= 0 && ni < nrm.size() ? nrm.get(ni) : new float[] { 0, 1, 0 };
        out.add(p[0]);
        out.add(p[1]);
        out.add(p[2]);
        out.add(t[0]);
        out.add(t[1]);
        out.add(n[0]);
        out.add(n[1]);
        out.add(n[2]);
    }

    private static int parseIndex(String s, int size) {
        int i = Integer.parseInt(s);
        return i > 0 ? i - 1 : size + i;
    }
}

package com.raishxn.gtna.client.renderer.machine.stage2;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IWorkableMultiController;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderManager;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.serialization.Codec;
import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.client.renderer.machine.MachineRenders;
import com.raishxn.gtna.common.data.structure.Stage2Structure;
import com.typeomega.lib.client.render.RenderStateGuard;
import com.typeomega.lib.client.render.ShaderPackBridge;
import com.typeomega.lib.client.render.StructurePreviewHook;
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
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * // EN: Shared 4-layer DynamicRender for all 27 Stage 2 (Waves 1-7) GTNA multiblocks (D-567/D-568).
 * // PT: DynamicRender compartilhado de 4 camadas para os 27 multiblocos da Etapa 2 (Ondas 1-7) no GTNA (D-567/D-568).
 * // ZH: 用于 GTNA 第二阶段（第1-7波）全部27个多方块的共享四层 DynamicRender（D-567/D-568）。
 */
@Mod.EventBusSubscriber(modid = GTNACORE.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Stage2DynamicRenderer extends DynamicRender<IMultiController, Stage2DynamicRenderer> {

    public static final Codec<Stage2DynamicRenderer> CODEC = Codec.STRING.xmap(
            Stage2DynamicRenderer::new, r -> r.name);
    public static final DynamicRenderType<IMultiController, Stage2DynamicRenderer> TYPE = DynamicRenderManager
            .register(GTNACORE.id("stage2/render"), new DynamicRenderType<>(CODEC));

    public static final List<String> MACHINES = List.of(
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

    private record Batch(String object, String material, float[] verts) {}

    private record MeshData(List<Batch> solid, List<Batch> emissive,
                            List<Batch> transparent, List<Batch> additive) {}

    private static final Map<String, MeshData> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, ResourceLocation> TEX_CACHE = new ConcurrentHashMap<>();
    private static final Map<Object, AnimState> STATES = new WeakHashMap<>();
    private static final double LOOP_TICKS = 80.0;

    private final String name;

    public Stage2DynamicRenderer(String name) {
        this.name = name;
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            CACHE.clear();
            STATES.clear();
        });
    }

    public static void registerPreviewHooks() {
        for (String id : MACHINES) {
            StructurePreviewHook.register(
                    GTNACORE.id(id),
                    (controller, mv, proj, eye, pt) -> renderPreview(id, controller, mv));
        }
    }

    private static MeshData mesh(String id) {
        return CACHE.computeIfAbsent(id, Stage2DynamicRenderer::loadMesh);
    }

    private static MeshData loadMesh(String id) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        String base = "models/multiblock/stage2/" + id + "/";
        return new MeshData(
                loadObj(rm, base + "solid.obj"),
                loadObj(rm, base + "opaque_emissive.obj"),
                loadObj(rm, base + "transparent.obj"),
                loadObj(rm, base + "additive.obj"));
    }

    private static ResourceLocation materialTex(String m) {
        return TEX_CACHE.computeIfAbsent(m, k -> {
            String lower = k.toLowerCase();
            String f = lower.contains("molten") || lower.contains("lava") || lower.contains("brasa")
                    ? "molten_base.png"
                    : lower.contains("glass") || lower.contains("fluid") || lower.contains("water")
                            ? "glass_base.png"
                            : lower.contains("steam") || lower.contains("vapor")
                                    ? "steam_base.png"
                                    : lower.contains("copper") ? "copper_base.png"
                                            : lower.contains("brass") ? "brass_base.png"
                                                    : lower.contains("bronze") ? "bronze_cast_base.png"
                                                            : lower.contains("iron") || lower.contains("dark")
                                                                    ? "black_iron_base.png"
                                                                    : lower.contains("emit") || lower.contains("glow")
                                                                            ? "signal_base.png"
                                                                            : "machined_steel_base.png";
            return GTNACORE.id("textures/multiblock/kit/" + f);
        });
    }

    private static void renderPreview(String id, IMultiController controller, Matrix4f modelView) {
        if (!MachineRenders.effects()) return;
        MeshData data = mesh(id);
        if (data.solid().isEmpty() && data.transparent().isEmpty()) return;
        var pos = controller.self().getPos();
        Direction front = controller.self().getFrontFacing();
        var grid = Stage2Structure.load(id);
        int[] cp = grid.controllerPort() != null ? grid.controllerPort().pos() : new int[] { 0, 0, 0 };
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack ps = new PoseStack();
        ps.last().pose().set(modelView);
        ps.translate(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(angleFor(front)));
        ps.translate(-cp[0] - 0.5, -cp[1] - 0.5, -cp[2] - 0.5);
        drawBatches(data.solid(), ps, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0f, false);
        drawBatches(data.transparent(), ps, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.6f, true);
        buffers.endBatch();
    }

    @Override
    public DynamicRenderType<IMultiController, Stage2DynamicRenderer> getType() {
        return TYPE;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    @Override
    public AABB getRenderBoundingBox(IMultiController controller) {
        return new AABB(controller.self().getPos()).inflate(20);
    }

    @Override
    public void render(IMultiController controller, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        var level = controller.self().getLevel();
        if (level == null || !controller.isFormed() || !MachineRenders.effects()) {
            STATES.remove(controller);
            return;
        }
        if (ShaderPackBridge.shadowPass()) return;
        Stage2MachineSound.track(name, controller);

        MeshData data = mesh(name);
        boolean running = controller instanceof IWorkableMultiController w && w.getRecipeLogic().isWorking();
        AnimState st = STATES.computeIfAbsent(controller, k -> new AnimState());
        st.update(level.getGameTime() + (double) partialTick, running);
        float phase = (float) ((st.clock % LOOP_TICKS) / LOOP_TICKS);

        var grid = Stage2Structure.load(name);
        int[] cp = grid.controllerPort() != null ? grid.controllerPort().pos() : new int[] { 0, 0, 0 };

        poseStack.pushPose();
        try {
            poseStack.translate(0.5, 0.5, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(angleFor(controller.self().getFrontFacing())));
            poseStack.translate(-cp[0] - 0.5, -cp[1] - 0.5, -cp[2] - 0.5);

            drawBatches(data.solid(), poseStack, buffers, packedLight, packedOverlay, 1.0f, false);
            if (running && st.weight > 0.01f) {
                drawBatches(data.emissive(), poseStack, buffers, LightTexture.FULL_BRIGHT, packedOverlay, 1.0f, false);
            }
            drawBatches(data.transparent(), poseStack, buffers, packedLight, packedOverlay, 0.6f, true);
            if (running && st.weight > 0.01f && !data.additive().isEmpty()) {
                if (ShaderPackBridge.inUse()) {
                    Matrix4f snap = new Matrix4f(poseStack.last().pose());
                    ShaderPackBridge.defer(() -> {
                        try (var guard = RenderStateGuard.capture()) {
                            PoseStack deferred = new PoseStack();
                            deferred.last().pose().set(snap);
                            var src = Minecraft.getInstance().renderBuffers().bufferSource();
                            drawAdditive(data.additive(), deferred, src, packedOverlay, phase, st.weight);
                            src.endBatch();
                        }
                    });
                } else {
                    drawAdditive(data.additive(), poseStack, buffers, packedOverlay, phase, st.weight);
                }
            }
        } finally {
            poseStack.popPose();
        }
    }

    private static void drawBatches(List<Batch> batches, PoseStack ps, MultiBufferSource buffers,
                                    int light, int overlay, float alpha, boolean translucent) {
        for (Batch b : batches) {
            var tex = materialTex(b.material());
            var out = buffers.getBuffer(translucent
                    ? RenderType.entityTranslucent(tex)
                    : RenderType.entityCutoutNoCull(tex));
            emit(out, ps.last(), b.verts(), light, overlay, alpha);
        }
    }

    private static void drawAdditive(List<Batch> batches, PoseStack ps, MultiBufferSource buffers,
                                     int overlay, float phase, float weight) {
        for (Batch b : batches) {
            var tex = materialTex(b.material());
            var out = buffers.getBuffer(RenderType.energySwirl(tex, phase, 0f));
            emit(out, ps.last(), b.verts(), LightTexture.FULL_BRIGHT, overlay, 0.35f * weight);
        }
    }

    private static void emit(VertexConsumer out, PoseStack.Pose pose, float[] v,
                             int light, int overlay, float alpha) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        Vector3f p = new Vector3f();
        Vector3f nm = new Vector3f();
        for (int i = 0; i < v.length; i += 24) {
            for (int k = 0; k < 3; k++) {
                int o = i + k * 8;
                p.set(v[o], v[o + 1], v[o + 2]).mulPosition(m);
                nm.set(v[o + 5], v[o + 6], v[o + 7]).mul(n).normalize();
                out.vertex(p.x, p.y, p.z).color(1f, 1f, 1f, alpha)
                        .uv(v[o + 3], v[o + 4]).overlayCoords(overlay).uv2(light)
                        .normal(nm.x, nm.y, nm.z).endVertex();
            }
            int o = i + 16;
            p.set(v[o], v[o + 1], v[o + 2]).mulPosition(m);
            nm.set(v[o + 5], v[o + 6], v[o + 7]).mul(n).normalize();
            out.vertex(p.x, p.y, p.z).color(1f, 1f, 1f, alpha)
                    .uv(v[o + 3], v[o + 4]).overlayCoords(overlay).uv2(light)
                    .normal(nm.x, nm.y, nm.z).endVertex();
        }
    }

    private static List<Batch> loadObj(ResourceManager rm, String path) {
        var opt = rm.getResource(GTNACORE.id(path));
        if (opt.isEmpty()) return List.of();
        List<float[]> pos = new ArrayList<>(), uv = new ArrayList<>(), nrm = new ArrayList<>();
        Map<String, List<Float>> buckets = new HashMap<>();
        String curObj = "default", curMat = "machined_steel";
        try (var r = new BufferedReader(new InputStreamReader(opt.get().open(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "o", "g" -> { if (parts.length >= 2) curObj = parts[1]; }
                    case "usemtl" -> { if (parts.length >= 2) curMat = parts[1]; }
                    case "v" -> { if (parts.length >= 4) pos.add(new float[] { Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3]) }); }
                    case "vt" -> { if (parts.length >= 3) uv.add(new float[] { Float.parseFloat(parts[1]), 1f - Float.parseFloat(parts[2]) }); }
                    case "vn" -> { if (parts.length >= 4) nrm.add(new float[] { Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3]) }); }
                    case "f" -> {
                        if (parts.length < 4) break;
                        var out = buckets.computeIfAbsent(curObj + "\0" + curMat, k -> new ArrayList<>());
                        for (int i = 1; i + 1 < parts.length - 1; i++) {
                            emitV(out, parts[1], pos, uv, nrm);
                            emitV(out, parts[i + 1], pos, uv, nrm);
                            emitV(out, parts[i + 2], pos, uv, nrm);
                        }
                    }
                    default -> {}
                }
            }
        } catch (Exception e) {
            GTNACORE.LOGGER.warn("Failed to read Stage 2 OBJ {}: {}", path, e.getMessage());
            return List.of();
        }
        List<Batch> res = new ArrayList<>();
        for (var e : buckets.entrySet()) {
            String[] om = e.getKey().split("\0", 2);
            List<Float> list = e.getValue();
            if (list.isEmpty()) continue;
            float[] arr = new float[list.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = list.get(i);
            res.add(new Batch(om[0], om[1], arr));
        }
        return res;
    }

    private static void emitV(List<Float> out, String token,
                              List<float[]> pos, List<float[]> uv, List<float[]> nrm) {
        String[] idx = token.split("/");
        int pi = parseIdx(idx[0], pos.size());
        int ti = idx.length > 1 && !idx[1].isEmpty() ? parseIdx(idx[1], uv.size()) : -1;
        int ni = idx.length > 2 && !idx[2].isEmpty() ? parseIdx(idx[2], nrm.size()) : -1;
        float[] p = pi >= 0 && pi < pos.size() ? pos.get(pi) : new float[] { 0, 0, 0 };
        float[] t = ti >= 0 && ti < uv.size() ? uv.get(ti) : new float[] { 0.5f, 0.5f };
        float[] n = ni >= 0 && ni < nrm.size() ? nrm.get(ni) : new float[] { 0, 1, 0 };
        out.add(p[0]); out.add(p[1]); out.add(p[2]);
        out.add(t[0]); out.add(t[1]);
        out.add(n[0]); out.add(n[1]); out.add(n[2]);
    }

    private static int parseIdx(String s, int size) {
        int i = Integer.parseInt(s);
        return i > 0 ? i - 1 : size + i;
    }

    private static float angleFor(Direction front) {
        return switch (front) {
            case EAST -> -90f;
            case SOUTH -> 180f;
            case WEST -> 90f;
            default -> 0f;
        };
    }

    private static final class AnimState {

        double prev = Double.NaN, clock;
        float weight;

        void update(double now, boolean running) {
            double dt = Double.isNaN(prev) ? 0.0 : Math.max(0.0, Math.min(4.0, now - prev));
            prev = now;
            if (running) {
                clock = (clock + dt) % (LOOP_TICKS * 4.0);
                weight = Math.min(1f, weight + (float) (dt / 6.0));
            } else {
                weight = Math.max(0f, weight - (float) (dt / 6.0));
            }
        }
    }
}

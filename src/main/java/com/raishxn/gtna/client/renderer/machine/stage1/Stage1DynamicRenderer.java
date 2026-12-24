package com.raishxn.gtna.client.renderer.machine.stage1;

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
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.Codec;
import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.client.renderer.machine.MachineRenders;
import com.raishxn.gtna.common.data.structure.Stage1Structure;
import com.typeomega.lib.client.render.RenderStateGuard;
import com.typeomega.lib.client.render.ShaderPackBridge;
import com.typeomega.lib.client.render.StructurePreviewHook;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * // EN: Shared 4-layer DynamicRender for all 17 Stage 1 (Lotes 1-4) GTNA multiblocks (D-567/D-568).
 * // PT: DynamicRender compartilhado de 4 camadas para os 17 multiblocos da Etapa 1 (Lotes 1-4) no GTNA (D-567/D-568).
 * // ZH: 用于 GTNA 第一阶段（第1-4批）全部17个多方块的共享四层 DynamicRender（D-567/D-568）。
 */
@Mod.EventBusSubscriber(modid = GTNACORE.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Stage1DynamicRenderer extends DynamicRender<IMultiController, Stage1DynamicRenderer> {

    public static final Codec<Stage1DynamicRenderer> CODEC = Codec.STRING.xmap(
            Stage1DynamicRenderer::new, r -> r.name);
    public static final DynamicRenderType<IMultiController, Stage1DynamicRenderer> TYPE = DynamicRenderManager
            .register(GTNACORE.id("stage1/render"), new DynamicRenderType<>(CODEC));

    private static final Map<Object, AnimState> STATES = new WeakHashMap<>();
    private static final float TAU = (float) (Math.PI * 2.0);
    private static final double LOOP_TICKS = 80.0; // 4 s continuous visual clock independent of recipes

    private static final Map<String, String> MACHINE_TO_MESH = Map.ofEntries(
            Map.entry("large_steam_bending", "bending"),
            Map.entry("large_steam_compressor", "compressor"),
            Map.entry("large_steam_crusher", "crusher"),
            Map.entry("large_steam_forming_press", "forming_press"),
            Map.entry("large_steam_hammer", "hammer"),
            Map.entry("large_steam_centrifuge", "centrifuge"),
            Map.entry("large_steam_cutting", "cutting"),
            Map.entry("large_steam_lathe", "lathe"),
            Map.entry("large_steam_mixer", "mixer"),
            Map.entry("large_steam_sifter", "sifter"),
            Map.entry("large_steam_alloy_smelter", "alloy_smelter"),
            Map.entry("large_steam_circuit_assembler", "circuit_assembler"),
            Map.entry("large_steam_extractor", "extractor"),
            Map.entry("large_steam_extruder", "extruder"),
            Map.entry("large_steam_storage_tank", "storage_tank"),
            Map.entry("universal_factory", "universal_factory"),
            Map.entry("lava_furnace", "lava_furnace"));

    private final String name;

    public Stage1DynamicRenderer(String name) {
        this.name = name;
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            Stage1MeshSet.clearCache();
            STATES.clear();
        });
    }

    public static void registerPreviewHooks() {
        for (var e : MACHINE_TO_MESH.entrySet()) {
            String machineId = e.getKey();
            String meshName = e.getValue();
            StructurePreviewHook.register(
                    GTNACORE.id(machineId),
                    (controller, mv, proj, eye, pt) -> renderPreview(meshName, controller, mv));
        }
    }

    private static void renderPreview(String meshName, IMultiController controller, Matrix4f modelView) {
        if (!MachineRenders.effects()) return;
        Stage1MeshSet mesh = Stage1MeshSet.get(meshName);
        if (mesh.layers.isEmpty()) return;
        var pos = controller.self().getPos();
        Direction front = controller.self().getFrontFacing();
        Stage1Structure.Grid grid = Stage1Structure.load(meshName);
        int[] cp = grid.controllerPort() != null ? grid.controllerPort().pos() : new int[] { 0, 0, 0 };
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack ps = new PoseStack();
        ps.last().pose().set(modelView);
        ps.translate(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(angleFor(front)));
        ps.translate(-cp[0] - 0.5, -cp[1] - 0.5, -cp[2] - 0.5);
        drawLayer(mesh, Stage1MeshSet.Layer.SOLID, ps, buffers, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 0f, 0f, false, true);
        drawLayer(mesh, Stage1MeshSet.Layer.TRANSPARENT, ps, buffers, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 0f, 0f, false, true);
        buffers.endBatch();
    }

    @Override
    public DynamicRenderType<IMultiController, Stage1DynamicRenderer> getType() {
        return TYPE;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    @Override
    public AABB getRenderBoundingBox(IMultiController controller) {
        var pos = controller.self().getPos();
        return new AABB(pos).inflate(14);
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
        Stage1MeshSet mesh = Stage1MeshSet.get(name);
        boolean running = controller instanceof IWorkableMultiController w && w.getRecipeLogic().isWorking();
        AnimState state = STATES.computeIfAbsent(controller, k -> new AnimState());
        state.update(level.getGameTime() + (double) partialTick, running);
        float phase = (float) ((state.clock % LOOP_TICKS) / LOOP_TICKS);

        Stage1Structure.Grid grid = Stage1Structure.load(name);
        int[] cp = grid.controllerPort() != null ? grid.controllerPort().pos() : new int[] { 0, 0, 0 };
        Direction front = controller.self().getFrontFacing();

        poseStack.pushPose();
        try {
            poseStack.translate(0.5, 0.5, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(angleFor(front)));
            poseStack.translate(-cp[0] - 0.5, -cp[1] - 0.5, -cp[2] - 0.5);

            drawLayer(mesh, Stage1MeshSet.Layer.SOLID, poseStack, buffers, packedLight, packedOverlay,
                    phase, state.weight, running, false);
            if (running && state.weight > 0.01f) {
                drawLayer(mesh, Stage1MeshSet.Layer.OPAQUE_EMISSIVE, poseStack, buffers, LightTexture.FULL_BRIGHT,
                        packedOverlay, phase, state.weight, true, false);
            }
            drawLayer(mesh, Stage1MeshSet.Layer.TRANSPARENT, poseStack, buffers, packedLight, packedOverlay,
                    phase, state.weight, running, false);
            if (running && state.weight > 0.01f) {
                var additive = mesh.layers.getOrDefault(Stage1MeshSet.Layer.ADDITIVE, List.of());
                if (!additive.isEmpty()) {
                    if (ShaderPackBridge.inUse()) {
                        Matrix4f snap = new Matrix4f(poseStack.last().pose());
                        ShaderPackBridge.defer(() -> {
                            try (var guard = RenderStateGuard.capture()) {
                                PoseStack deferred = new PoseStack();
                                deferred.last().pose().set(snap);
                                var src = Minecraft.getInstance().renderBuffers().bufferSource();
                                drawAdditive(mesh, additive, deferred, src, packedOverlay, phase, state.weight);
                                src.endBatch();
                            }
                        });
                    } else {
                        drawAdditive(mesh, additive, poseStack, buffers, packedOverlay, phase, state.weight);
                    }
                }
            }
        } finally {
            poseStack.popPose();
        }
    }

    private static void drawLayer(Stage1MeshSet mesh, Stage1MeshSet.Layer layer, PoseStack ps,
                                  MultiBufferSource buffers, int packedLight, int packedOverlay,
                                  float phase, float weight, boolean running, boolean preview) {
        var batches = mesh.layers.getOrDefault(layer, List.of());
        for (var batch : batches) {
            if (layer == Stage1MeshSet.Layer.TRANSPARENT && !running &&
                    !Stage1MeshSet.isPermanentTransparent(batch.object())) {
                continue;
            }
            var tex = Stage1MeshSet.materialTexture(batch.material());
            RenderType rt = layer == Stage1MeshSet.Layer.TRANSPARENT
                    ? RenderType.entityTranslucent(tex)
                    : RenderType.entityCutoutNoCull(tex);
            var out = buffers.getBuffer(rt);
            float alpha = layer == Stage1MeshSet.Layer.TRANSPARENT
                    ? (batch.material().contains("vapor") ? 0.25f * weight : 0.65f)
                    : 1.0f;
            ps.pushPose();
            if (!preview && weight > 0.001f) applyGroupTransform(ps, mesh, batch.object(), phase, weight);
            mesh.drawBatch(batch, ps.last(), out, packedLight, packedOverlay, 1f, 1f, 1f, alpha);
            ps.popPose();
        }
    }

    private static void drawAdditive(Stage1MeshSet mesh, List<Stage1MeshSet.Batch> batches,
                                     PoseStack ps, MultiBufferSource buffers, int overlay,
                                     float phase, float weight) {
        for (var batch : batches) {
            var tex = Stage1MeshSet.materialTexture(batch.material());
            var out = buffers.getBuffer(RenderType.energySwirl(tex, phase, 0f));
            ps.pushPose();
            applyGroupTransform(ps, mesh, batch.object(), phase, weight);
            mesh.drawBatch(batch, ps.last(), out, LightTexture.FULL_BRIGHT, overlay, 1f, 1f, 1f, 0.35f * weight);
            ps.popPose();
        }
    }

    private static void applyGroupTransform(PoseStack ps, Stage1MeshSet mesh, String objName,
                                            float phase, float weight) {
        for (var g : mesh.groups.values()) {
            if (!objName.startsWith(g.name())) continue;
            if ("rotation".equals(g.type())) {
                float ang = TAU * phase * g.turns() * weight;
                Quaternionf q = switch (g.axis()) {
                    case 0 -> Axis.XP.rotation(ang);
                    case 1 -> Axis.YP.rotation(ang);
                    default -> Axis.ZP.rotation(ang);
                };
                ps.translate(g.pivot()[0], g.pivot()[1], g.pivot()[2]);
                ps.mulPose(q);
                ps.translate(-g.pivot()[0], -g.pivot()[1], -g.pivot()[2]);
            } else if ("translation".equals(g.type())) {
                float d = (float) Math.sin(TAU * phase) * g.stroke() * weight;
                ps.translate(g.axis() == 0 ? d : 0f, g.axis() == 1 ? d : 0f, g.axis() == 2 ? d : 0f);
            }
            return;
        }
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

        double prev = Double.NaN;
        double clock;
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

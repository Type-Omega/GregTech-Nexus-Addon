package com.raishxn.gtna.client.renderer.machine;

import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderManager;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.common.data.multiblock.GTNAMultiBlockFileReader;
import com.raishxn.gtna.common.machine.multiblock.energy.NexusMEHyperCoreMachine;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

/** Holography fitted to the production Hypercore; gameplay state comes only from the controller. */
public final class HypercoreRenderer extends DynamicRender<NexusMEHyperCoreMachine, HypercoreRenderer> {

    public static final Codec<HypercoreRenderer> CODEC = Codec.unit(HypercoreRenderer::new);
    public static final DynamicRenderType<NexusMEHyperCoreMachine, HypercoreRenderer> TYPE = DynamicRenderManager
            .register(GTNACORE.id("nexus_me_hypercore/render"), new DynamicRenderType<>(CODEC));

    private static final int REACH = 160;
    private static final Map<BlockPos, NexusMEHyperCoreMachine> QUEUE = new LinkedHashMap<>();
    /**
     * Glass chamber centre as two (up, left, forward) offsets from the controller whose midpoint is the exact centre
     * (the chamber is an even number of blocks wide), and its half height.
     */
    private static int[] centre, centreHi;
    private static float halfHeight = 8;

    @Override
    public DynamicRenderType<NexusMEHyperCoreMachine, HypercoreRenderer> getType() {
        return TYPE;
    }

    @Override
    public boolean shouldRender(NexusMEHyperCoreMachine machine, Vec3 cameraPos) {
        return machine.isFormed() && MachineRenders.effects();
    }

    @Override
    public boolean shouldRenderOffScreen(NexusMEHyperCoreMachine machine) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return MachineRenders.reach(REACH);
    }

    @Override
    public AABB getRenderBoundingBox(NexusMEHyperCoreMachine machine) {
        return new AABB(at(machine, centre())).inflate(24).expandTowards(0, 8, 0);
    }

    @Override
    public void render(NexusMEHyperCoreMachine machine, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int light, int overlay) {
        if (machine.getLevel() != null && machine.isFormed())
            QUEUE.put(machine.getPos().immutable(), machine);
    }

    private static int[] centre() {
        if (centre == null) readLayout();
        return centre;
    }

    private static void readLayout() {
        String[][] aisles = GTNAMultiBlockFileReader.loadAisles("nexus_me_hypercore");
        int[] q = null, lo = { Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE }, hi = { -1, -1, -1 };
        for (int a = 0; a < aisles.length; a++)
            for (int r = 0; r < aisles[a].length; r++)
                for (int c = 0; c < aisles[a][r].length(); c++) {
                    char ch = aisles[a][r].charAt(c);
                    if (ch == 'Q') q = new int[] { r, c, a };
                    if (ch != 'J') continue;
                    int[] p = { r, c, a };
                    for (int i = 0; i < 3; i++) {
                        lo[i] = Math.min(lo[i], p[i]);
                        hi[i] = Math.max(hi[i], p[i]);
                    }
                }
        if (q == null || hi[0] < 0) throw new IllegalStateException("Hypercore pattern has no controller/chamber");
        centre = new int[3];
        centreHi = new int[3];
        for (int i = 0; i < 3; i++) {
            centre[i] = Math.floorDiv(lo[i] + hi[i], 2) - q[i];
            centreHi[i] = Math.floorDiv(lo[i] + hi[i] + 1, 2) - q[i];
        }
        halfHeight = Math.max(2, (hi[0] - lo[0]) / 2f - 1.5f);
    }

    private static BlockPos at(NexusMEHyperCoreMachine m, int[] off) {
        return RelativeDirection.offsetPos(m.getPos(), m.getFrontFacing(), m.getUpwardsFacing(), m.isFlipped(),
                off[0], off[1], off[2]);
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        // EN: drawn after block entities and before translucent blocks: the chamber glass is then blended over the
        // EN: hologram, so it shows through the glass; after the translucent pass the glass depth hid it entirely.
        // PT: desenhado depois das block entities e antes dos blocos translúcidos: o vidro da câmara é misturado por
        // PT: cima do holograma, que aparece através dele; depois do passe translúcido a profundidade do vidro o
        // PT: escondia por inteiro.
        // ZH: 在方块实体之后、半透明方块之前绘制：腔室玻璃随后叠加混合在全息影像上，使其透过玻璃可见；若在半透明阶段之后
        // ZH: 绘制，玻璃的深度会将其完全遮住。
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || QUEUE.isEmpty()) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        float time = (float) ((net.minecraft.Util.getMillis() % 3_600_000L) / 1000.0);
        try {
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            MachineRenders.depthTested();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            for (var m : QUEUE.values()) {
                if (m.isInValid() || !m.isFormed()) continue;
                BlockPos c = at(m, centre());
                if (!MachineRenders.inReach(c, cam, REACH)) continue;
                BlockPos c2 = at(m, centreHi);
                pose.pushPose();
                try {
                    pose.translate((c.getX() + c2.getX()) / 2.0 + 0.5 - cam.x,
                            (c.getY() + c2.getY()) / 2.0 + 0.5 - cam.y,
                            (c.getZ() + c2.getZ()) / 2.0 + 0.5 - cam.z);
                    draw(m, new Matrix4f(pose.last().pose()), time);
                } finally {
                    pose.popPose();
                }
            }
        } finally {
            QUEUE.clear();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableCull();
        }
    }

    private static void draw(NexusMEHyperCoreMachine m, Matrix4f centre, float time) {
        if (m.getLevel() == null) return;
        float age = HypercorePhaseGeometry.age(m.isFormed(), m.isTranscendentMode(), m.phaseStartTick(),
                m.getLevel().getGameTime(), Minecraft.getInstance().getFrameTime());
        int busy = m.busyCpus();
        Matrix4f facing = new Matrix4f(centre).rotateY((float) Math.toRadians(-m.getFrontFacing().toYRot()));
        HypercorePhaseOptics.draw(facing, time, age, busy, halfHeight, MachineRenders.high());
    }
}

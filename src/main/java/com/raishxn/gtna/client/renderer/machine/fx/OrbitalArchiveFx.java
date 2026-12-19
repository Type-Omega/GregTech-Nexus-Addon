package com.raishxn.gtna.client.renderer.machine.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.raishxn.gtna.client.renderer.machine.MachineRenders;
import com.raishxn.gtna.common.data.multiblock.OrbitalBays;
import com.raishxn.gtna.common.machine.multiblock.energy.MEStorageMachine;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class OrbitalArchiveFx {

    private static final double TAU = Math.PI * 2;

    private OrbitalArchiveFx() {}

    public static void draw(MEStorageMachine m, Matrix4f view, Matrix4f projection, float time) {
        if (!m.isFormed() || !m.isOrbital() || m.getLevel() == null) return;
        BlockPos origin = m.getPos();
        var left = OrbitalBays.world(m, 1, 2, 47).subtract(origin);
        var up = OrbitalBays.world(m, 0, 3, 47).subtract(origin);
        var front = OrbitalBays.world(m, 0, 2, 48).subtract(origin);
        var pose = new Matrix4f(view).mul(new Matrix4f(left.getX(), left.getY(), left.getZ(), 0,
                up.getX(), up.getY(), up.getZ(), 0, front.getX(), front.getY(), front.getZ(), 0, 0, 0, 0, 1))
                .translate(0, -OrbitalBays.DOCK_Y - .5f, -OrbitalBays.DOCK_Z);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        try {
            OrbitalArchiveMesh.draw(pose, projection);
            drawCassettes(m, pose, projection);
        } finally {
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int bank = 0, hot = m.writeBay();
        long elapsed = m.getLevel().getGameTime() - m.writeTick();
        for (var ring : OrbitalArchiveMesh.Ring.values()) {
            float r = (ring.color >> 16 & 255) / 255f, g = (ring.color >> 8 & 255) / 255f;
            float blue = (ring.color & 255) / 255f;
            for (int i = 0; i < ring.count; i++) {
                int bay = bank + i, cores = m.bayCores(bay);
                var seat = OrbitalBays.socket(bay);
                var dock = OrbitalArchiveMesh.mount(new Matrix4f(pose), seat);
                float half = (seat.width() - .36f) * .34f;
                float z = cores > 0 ? .316f + travel(m, bay, seat) : .224f;
                float y = cores > 0 ? .055f : -.32f;
                FxDraw.line(b, dock, new Vector3f(-half, y, z), new Vector3f(half, y, z),
                        .026f, r, g, blue, .18f, .18f);
                if (cores > 0) {
                    float gl = m.renderOnline() ? .92f : .47f;
                    FxDraw.line(b, dock, new Vector3f(-half, y, z), new Vector3f(-half + half * .25f * cores, y, z),
                            .036f, r, g, blue, gl, gl);
                }
            }
            if (hot >= bank && hot < bank + ring.count && elapsed >= 0 && elapsed < 60 && m.renderOnline()) {
                double a = TAU * ((hot - bank + .5) / ring.count + elapsed / 64.);
                int points = MachineRenders.detail(15, 6);
                for (float off : new float[] { .42f, 1.56f }) {
                    for (int j = 0; j < points; j++) {
                        double b0 = a - j * .38 / points;
                        var p = ring.point(b0, ring.radius + off, 5.27f);
                        var q = ring.point(b0 - .38 / points, ring.radius + off, 5.27f);
                        float power = (1 - j / (float) points) * (1 - elapsed / 60f);
                        FxDraw.line(b, pose, p, q, .17f, r, g, blue, power, power * .92f);
                    }
                }
            }
            bank += ring.count;
        }
        Tesselator.getInstance().end();
    }

    private static void drawCassettes(MEStorageMachine m, Matrix4f pose, Matrix4f projection) {
        for (int i = 0; i < OrbitalBays.COUNT; i++) {
            if (m.bayCores(i) == 0) continue;
            var seat = OrbitalBays.socket(i);
            var dock = OrbitalArchiveMesh.mount(new Matrix4f(pose), seat);
            OrbitalArchiveMesh.carriage(dock, projection, seat.width(), travel(m, i, seat));
        }
    }

    private static float travel(MEStorageMachine m, int bay, OrbitalBays.Socket seat) {
        if (m.latchBay() != bay) return 0;
        float t = (m.getLevel().getGameTime() - m.latchTick() + Minecraft.getInstance().getFrameTime()) / 26f;
        if (t < 0 || t >= 1) return 0;
        // EN: the importer verifies the entire stroke against all 29,338 fixed blocks AND all 768 possible cores.
        // PT: o importador verifica o curso inteiro contra os 29.338 blocos fixos E todos os 768 núcleos possíveis.
        // ZH: 导入器验证整个行程不与全部 29,338 个固定方块及 768 个可能的核心相交。
        return (seat.depth() - .37f) * (1 - t * t * (3 - 2 * t));
    }
}

package com.raishxn.gtna.client.renderer.machine.fx;

import net.minecraft.client.renderer.GameRenderer;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.raishxn.gtna.common.data.multiblock.OrbitalBays;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class OrbitalArchiveMesh {

    enum Ring {

        INDEX(24, 18, 29, .38f, 0, 0x39ffd6),
        TRANSFER(32, 28, 33, 0, -.40f, 0x3899ff),
        ARCHIVE(40, 38, 38, .26f, .26f, 0xff9f37);

        final int count, radius, base, color;
        final float tiltX, tiltZ;

        Ring(int count, int radius, int base, float tiltX, float tiltZ, int color) {
            this.count = count;
            this.radius = radius;
            this.base = base;
            this.tiltX = tiltX;
            this.tiltZ = tiltZ;
            this.color = color;
        }

        Vector3f point(double angle, float r, float height) {
            float x = r * (float) Math.cos(angle), z = r * (float) Math.sin(angle);
            return new Vector3f(x, base + tiltX * x + tiltZ * z + height, z);
        }
    }

    private static final int GRAPHITE = 0x34424f, STEEL = 0x7894a6, BRASS = 0xc49b67;
    private static VertexBuffer chassis;
    private static final VertexBuffer[] CARRIAGES = new VertexBuffer[2];
    private static final float TAU = (float) (2 * Math.PI);

    private OrbitalArchiveMesh() {}

    static void draw(Matrix4f pose, Matrix4f projection) {
        if (chassis == null) chassis = bake();
        FxMeshes.draw(chassis, pose, projection, GameRenderer.getPositionColorShader());
    }

    private static VertexBuffer bake() {
        var buf = new BufferBuilder(1024 * 1024);
        buf.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int side : new int[] { -1, 1 }) {
            var rail = new Matrix4f().translate(side * 5.14f, 9, 24);
            panel(buf, rail, 0, 0, 0, .19f, .30f, 35.4f, STEEL);
            for (int z = -15; z <= 15; z += 3)
                panel(buf, rail, 0, -.37f, z, .28f, .77f, .32f, BRASS);
        }
        int index = 0;
        for (Ring ring : Ring.values()) {
            for (float offset : new float[] { .42f, 1.56f }) {
                tube(buf, ring, ring.radius + offset, 4.94f, .24f, GRAPHITE);
                tube(buf, ring, ring.radius + offset, 5.185f, .075f, dim(ring.color, .6f));
            }
            for (int i = 0; i < ring.count; i++, index++) {
                var seat = OrbitalBays.socket(index);
                var dock = mount(new Matrix4f(), seat);
                float half = seat.width() / 2;
                for (int side : new int[] { -1, 1 }) {
                    panel(buf, dock, side * (half - .09f), 0, .11f, .15f, .69f, .12f, STEEL);
                    panel(buf, dock, side * (half - .09f), .25f, .17f, .16f, .15f, .10f, BRASS);
                    for (int rib = -1; rib <= 1; rib++)
                        panel(buf, dock, side * (half - .09f), rib * .13f, .21f, .15f, .04f, .12f, GRAPHITE);
                }
                panel(buf, dock, 0, -.33f, .15f, seat.width() - .04f, .12f, .14f, STEEL);
                var mount = ring.point(i * TAU / ring.count, ring.radius + .99f, 4.67f);
                var bracket = new Matrix4f().translate(mount).rotateY((float) (-i * TAU / ring.count + Math.PI / 2));
                panel(buf, bracket, 0, 0, 0, .63f, .29f, 1.83f, i % 4 == 0 ? BRASS : STEEL);
                panel(buf, bracket, 0, -.88f, 0, .23f, 1.6f, .99f, GRAPHITE);
            }
        }
        return upload(buf);
    }

    static Matrix4f mount(Matrix4f pose, OrbitalBays.Socket seat) {
        return pose.translate(seat.x(), seat.y(), seat.z()).rotateY((float) Math.atan2(seat.nx(), seat.nz()));
    }

    static void carriage(Matrix4f dock, Matrix4f projection, float width, float travel) {
        int type = width < 1 ? 0 : 1;
        if (CARRIAGES[type] == null) CARRIAGES[type] = bakeCarriage(width);
        FxMeshes.draw(CARRIAGES[type], dock.translate(0, 0, travel), projection, GameRenderer.getPositionColorShader());
    }

    private static VertexBuffer bakeCarriage(float width) {
        var b = new BufferBuilder(32768);
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        var slide = new Matrix4f();
        float plate = width - .36f;
        panel(b, slide, 0, 0, .18f, plate, .49f, .21f, GRAPHITE);
        panel(b, slide, 0, .24f, .21f, plate, .07f, .21f, 0xc9d4d8);
        panel(b, slide, 0, -.23f, .2f, plate, .06f, .16f, STEEL);
        panel(b, slide, plate * .39f, .02f, .30f, .055f, .27f, .05f, BRASS);
        for (int bit = -1; bit <= 1; bit++)
            panel(b, slide, bit * plate * .12f, -.11f, .296f, plate * .07f, .038f, .029f, 0xc7d7d8);
        return upload(b);
    }

    private static VertexBuffer upload(BufferBuilder b) {
        var mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
        mesh.bind();
        mesh.upload(b.end());
        VertexBuffer.unbind();
        return mesh;
    }

    private static void tube(BufferBuilder b, Ring ring, float r, float h, float radius, int color) {
        int steps = 128, profile = 8;
        var identity = new Matrix4f();
        for (int k = 0; k < steps; k++) {
            for (int j = 0; j < profile; j++) {
                Vector3f[] v = new Vector3f[4];
                for (int n = 0; n < 4; n++) {
                    double a = TAU * (k + (n == 1 || n == 2 ? 1 : 0)) / steps;
                    double s = TAU * (j + (n >= 2 ? 1 : 0)) / profile;
                    v[n] = ring.point(a, r + radius * (float) Math.cos(s), h + radius * (float) Math.sin(s));
                }
                quad(b, identity, v, dim(color, .68f + .29f * (float) Math.sin(TAU * (j + .5f) / profile)));
            }
        }
    }

    private static void panel(BufferBuilder b, Matrix4f pose, float x, float y, float z, float w, float h, float d,
                              int color) {
        float wx = w / 2, hz = d / 2, chamfer = Math.min(.075f, Math.min(wx, hz) * .46f);
        float[] px = { -wx + chamfer, wx - chamfer, wx, wx, wx - chamfer, -wx + chamfer, -wx, -wx };
        float[] pz = { -hz, -hz, -hz + chamfer, hz - chamfer, hz, hz, hz - chamfer, -hz + chamfer };
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) % 8;
            var a = new Vector3f(x + px[i], y - h / 2, z + pz[i]);
            var c = new Vector3f(x + px[j], y + h / 2, z + pz[j]);
            var low = new Vector3f(c.x, a.y, c.z);
            var high = new Vector3f(a.x, c.y, a.z);
            quad(b, pose, new Vector3f[] { a, low, c, high }, dim(color, .58f + .3f * (float) Math.cos(i * .785f)));
            triangle(b, pose, high, c, new Vector3f(x, c.y, z), color);
            triangle(b, pose, low, a, new Vector3f(x, a.y, z), dim(color, .45f));
        }
    }

    private static int dim(int rgb, float d) {
        return (int) ((rgb >> 16 & 255) * d) << 16 | (int) ((rgb >> 8 & 255) * d) << 8 | (int) ((rgb & 255) * d);
    }

    private static void quad(BufferBuilder b, Matrix4f pose, Vector3f[] v, int col) {
        triangle(b, pose, v[0], v[1], v[2], col);
        triangle(b, pose, v[0], v[2], v[3], col);
    }

    private static void triangle(BufferBuilder b, Matrix4f pose, Vector3f p, Vector3f q, Vector3f r, int color) {
        for (var v : new Vector3f[] { p, q, r })
            b.vertex(pose, v.x, v.y, v.z).color(color >> 16 & 255, color >> 8 & 255, color & 255, 255).endVertex();
    }
}

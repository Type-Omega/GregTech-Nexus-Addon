package com.raishxn.gtna.client.renderer.machine;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.raishxn.gtna.client.renderer.machine.HypercorePhaseGeometry.P;
import org.joml.Matrix4f;

import static com.raishxn.gtna.client.renderer.machine.HypercorePhaseGeometry.*;

/** A single additive batch: amethyst leaves, brushed meridians, then (only in phase) the two-sided wavefront. */
final class HypercorePhaseOptics {

    private static final int AMETHYST = 0xad6bec, VIOLET = 0x77308e, BLUSH = 0xeeabd9, CHAMPAGNE = 0xffc393,
            PALLADIUM = 0xcac3db, WHITE = 0xffe7d9;

    private static Geometry geometry;

    private record Geometry(float height, P[][] facets, P[][] cage, P[][] wave) {

        private Geometry(float h) {
            this(h, new P[12][5], new P[16][9], new P[113][2]);
            for (int i = 0; i < 12; i++) {
                double a = TAU * i / 12;
                facets[i] = new P[] { facet(a + .08, h * .83, .42), facet(a - .06, -h * .8, .42),
                        facet(a - .16, h * .20, .82), facet(a + .16, h * .20, .82), facet(a, -h * .10, 1) };
            }
            for (int i = 0; i < cage.length; i++)
                for (int j = 0; j < 9; j++) cage[i][j] = meridian(i, j / 8f, h);
            for (int i = 0; i < wave.length; i++) {
                double t = TAU * i / 112;
                wave[i][0] = loop(t, -1, h + 10.9f);
                wave[i][1] = loop(t, 1, h + 10.9f);
            }
        }
    }

    private HypercorePhaseOptics() {}

    static void draw(Matrix4f pose, float time, float age, int busy, float h, boolean high) {
        var shader = StellarShaders.additiveColor();
        if (shader == null) return;
        if (geometry == null || geometry.height != h) geometry = new Geometry(h);
        var b = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(() -> shader);
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float sync = ease(age, 0, 2.6f), pulse = (float) (0.5 + 0.5 * Math.sin(time * 2));
        for (int i = 0; i < 12; i++) {
            P[] f = geometry.facets[i];
            P top = f[0], lower = f[1], l = f[2], r = f[3], tip = f[4];
            tri(b, pose, top, l, tip, i % 3 == 0 ? BLUSH : AMETHYST, .37f + .11f * pulse);
            tri(b, pose, top, tip, r, VIOLET, .46f);
            tri(b, pose, lower, tip, l, AMETHYST, .21f);
            tri(b, pose, lower, r, tip, BLUSH, .22f);
            line(b, pose, top, r, .031f, CHAMPAGNE, .83f);
            line(b, pose, r, tip, .035f, PALLADIUM, .77f);
            line(b, pose, tip, lower, .025f, AMETHYST, .81f);
        }
        int activePoles = Math.min(16, 2 * (32 - Integer.numberOfLeadingZeros(Math.max(busy, 0))));
        for (int i = 0; i < 16; i += high ? 1 : 2) {
            P prev = geometry.cage[i][0];
            for (int j = 1; j <= 8; j++) {
                P next = geometry.cage[i][j];
                line(b, pose, prev, next, .047f, PALLADIUM, .42f);
                prev = next;
            }
            if (((i * 7) & 15) < activePoles || age >= 0) {
                double f = time * .38 + i * .147 * (1 - sync);
                float u = (float) (f - Math.floor(f));
                P head = meridian(i, u, h), tail = meridian(i, Math.max(0, u - .08f), h);
                line(b, pose, tail, head, .084f, CHAMPAGNE, .90f);
            }
        }
        if (age >= 0) project(b, pose, time, age, h, high);
        Tesselator.getInstance().end();
    }

    private static void project(BufferBuilder b, Matrix4f m, float time, float age, float h, boolean high) {
        // EN: the production roof is solid. The projector begins on its upper face, not inside the preview's bore.
        // PT: o teto real é maciço. O projetor começa sobre a face superior, não no furo da maquete.
        // ZH: 实际顶盖为实体，投影从其上表面发出，而非从概念模型的空孔中射出。
        float lens = h + 3.5f, rise = ease(age, 1.15f, 4.5f), bloom = ease(age, 3.6f, 7);
        if (rise <= 0) return;
        for (int i = 0; i < (high ? 6 : 3); i++) {
            int steps = high ? 24 : 12;
            double a = TAU * i / (high ? 6 : 3);
            P previous = polar(a, 2.7, lens);
            for (int j = 1; j <= steps; j++) {
                double u = j * rise / steps;
                P next = polar(a + 1.6 * u, 2.7 * (1 - u) + 0.25 * u, lens + 7.4 * u);
                line(b, m, previous, next, .041f, i % 2 == 0 ? AMETHYST : WHITE, .77f * rise);
                previous = next;
            }
        }
        if (bloom <= 0) return;
        int stride = high ? 1 : 2;
        for (int i = 0; i < 112; i += stride) {
            double t = TAU * i / 112;
            P lo = geometry.wave[i][0], hi = geometry.wave[i][1], nextLo = geometry.wave[i + stride][0],
                    nextHi = geometry.wave[i + stride][1];
            float front = (float) Math.max(0, Math.cos(2 * t - time * 1.7));
            float alpha = bloom * (.22f + .25f * front * front * front);
            tri(b, m, lo, nextLo, hi, AMETHYST, alpha);
            tri(b, m, hi, nextLo, nextHi, BLUSH, alpha);
            line(b, m, lo, nextLo, .073f, CHAMPAGNE, .93f * bloom);
            line(b, m, hi, nextHi, .045f, WHITE, (.56f + .42f * front) * bloom);
        }
    }

    private static void tri(BufferBuilder b, Matrix4f m, P a, P c, P d, int color, float alpha) {
        vertex(b, m, a, color, alpha);
        vertex(b, m, c, color, alpha);
        vertex(b, m, d, color, alpha);
    }

    private static void vertex(BufferBuilder b, Matrix4f m, P p, int rgb, float alpha) {
        b.vertex(m, p.x(), p.y(), p.z()).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * alpha))
                .endVertex();
    }

    private static void line(BufferBuilder b, Matrix4f m, P p, P q, float w, int rgb, float alpha) {
        float dx = q.x() - p.x(), dy = q.y() - p.y(), dz = q.z() - p.z();
        float norm = (float) Math.hypot(dx, dz);
        if (norm + Math.abs(dy) < 1e-6f) return;
        float sx = norm < 1e-6f ? w : w * dz / norm, sz = norm < 1e-6f ? 0 : -w * dx / norm;
        quad(b, m, p, q, sx, 0, sz, rgb, alpha);
        float scale = 1 / (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        quad(b, m, p, q, dy * sz * scale, (dz * sx - dx * sz) * scale, -dy * sx * scale, rgb, alpha);
    }

    private static void quad(BufferBuilder b, Matrix4f m, P p, P q, float x, float y, float z, int rgb, float alpha) {
        v(b, m, p, -x, -y, -z, rgb, alpha);
        v(b, m, p, x, y, z, rgb, alpha);
        v(b, m, q, x, y, z, rgb, alpha);
        v(b, m, p, -x, -y, -z, rgb, alpha);
        v(b, m, q, x, y, z, rgb, alpha);
        v(b, m, q, -x, -y, -z, rgb, alpha);
    }

    private static void v(BufferBuilder b, Matrix4f m, P p, float x, float y, float z, int rgb, float alpha) {
        b.vertex(m, p.x() + x, p.y() + y, p.z() + z)
                .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * alpha)).endVertex();
    }
}

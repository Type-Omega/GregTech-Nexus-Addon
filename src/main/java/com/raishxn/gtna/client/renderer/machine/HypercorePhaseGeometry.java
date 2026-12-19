package com.raishxn.gtna.client.renderer.machine;

/** Chamber and projected-field coordinates in blocks relative to the centre of the real laminated glass. */
final class HypercorePhaseGeometry {

    static final double TAU = 2 * Math.PI;

    record P(float x, float y, float z) {}

    private HypercorePhaseGeometry() {}

    static float age(boolean formed, boolean transcendence, long start, long now, float partial) {
        return !formed || !transcendence || start < 0 || now < start ? -1 :
                Math.min(7, ((now - start) + partial) / 20f);
    }

    static float ease(float age, float first, float last) {
        float u = Math.max(0, Math.min(1, (age - first) / (last - first)));
        return u * u * (3 - 2 * u);
    }

    static P polar(double a, double r, double y) {
        return new P((float) (r * Math.cos(a)), (float) y, (float) (r * Math.sin(a)));
    }

    static P facet(double a, double y, double relief) {
        // EN: wrap the solid 6x6 conduit instead of placing a crystal inside it.
        // PT: vista o duto maciço de 6x6, sem colocar o cristal dentro dele.
        // ZH: 让晶面包围实心 6×6 导管，而不是放在导管内部。
        double inner = 3 / Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a)));
        return polar(a, inner + 0.15 + relief * (4.63 - inner - 0.15), y);
    }

    static P meridian(int pole, float u, float h) {
        return polar(TAU * pole / 16 + (u - 0.5) * 0.28, 4.58 + 0.17 * Math.sin(Math.PI * u), (2 * u - 1) * h);
    }

    static P loop(double t, double rail, float base) {
        double s = Math.sin(t), c = Math.cos(t), s2 = Math.sin(2 * t), c2 = Math.cos(2 * t);
        double dx = 13.3 * c, dy = 7.8 * c2 + 1.25 * c;
        double r = rail * (0.26 + 0.56 * Math.abs(s)) / Math.hypot(dx, dy);
        return new P((float) (13.3 * s - r * dy), (float) (base + 3.9 * s2 + 1.25 * s + r * dx),
                (float) (3.25 * c + 2.5 * s + 1.4 * s2 + rail * 0.13 * s));
    }
}

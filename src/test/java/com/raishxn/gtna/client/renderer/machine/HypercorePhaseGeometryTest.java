package com.raishxn.gtna.client.renderer.machine;

import java.io.DataInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.raishxn.gtna.client.renderer.machine.HypercorePhaseGeometry.*;

public final class HypercorePhaseGeometryTest {

    private HypercorePhaseGeometryTest() {}

    public static void main(String[] args) throws Exception {
        check(age(false, true, 0, 300, 0) < 0, "showcase/unformed");
        check(age(true, false, 0, 300, 1) < 0, "ordinary/parallel crafting");
        check(age(true, true, -1, 300, 0) < 0, "unsynchronized clock");
        check(age(true, true, 80, 79, 1) < 0, "server stamp ahead of client");
        check(age(true, true, 80, 80, 0) == 0 && age(true, true, 80, 100, 0) == 1 &&
                age(true, true, 80, 600, 0) == 7, "start/progress/steady");
        check(ease(1, 1.15f, 4.5f) == 0 && ease(3, 3.6f, 7) == 0, "synchronization precedes beam and wave");
        byte[][][] grid;
        try (var in = new DataInputStream(
                Files.newInputStream(Path.of("src/main/resources/pattern/nexus_me_hypercore.mbs")))) {
            grid = new byte[in.readInt()][][];
            for (int z = 0; z < grid.length; z++) {
                grid[z] = new byte[in.readInt()][];
                for (int y = 0; y < grid[z].length; y++) grid[z][y] = in.readNBytes(in.readInt());
            }
        }
        // EN: test the production grid, not the 256-slot visual study; origin is the midpoint of its glass.
        // PT: teste a grade real, não a maquete de 256 posições; a origem é o ponto médio do vidro.
        // ZH: 检验实际结构而非 256 槽的概念模型，原点取玻璃腔中心。
        for (int i = 0; i < 16; i++) for (int step = 0; step <= 100; step++)
            clear(grid, meridian(i, step / 100f, 8), .09f);
        for (int i = 0; i < 12; i++) {
            double a = TAU * i / 12;
            P top = facet(a + .08, 6.64, .42), base = facet(a - .06, -6.4, .42), tip = facet(a, -.8, 1);
            for (double offset : new double[] { -.16, .16 }) {
                P corner = facet(a + offset, 1.6, .82);
                for (P end : new P[] { top, base }) for (int u = 0; u <= 32; u++)
                    for (int v = 0; v <= 32 - u; v++) {
                        float k = u / 32f, j = v / 32f, l = 1 - k - j;
                        clear(grid,
                                new P(k * end.x() + j * corner.x() + l * tip.x(),
                                        k * end.y() + j * corner.y() + l * tip.y(),
                                        k * end.z() + j * corner.z() + l * tip.z()),
                                .04f);
                    }
            }
        }
        for (int i = 0; i <= 720; i++) for (float rail : new float[] { -1, 0, 1 })
            check(loop(i * TAU / 720, rail, 18.9f).y() > 11.5, "wave clears the roof");
        check(loop(0, 0, 18.9f).z() - loop(Math.PI, 0, 18.9f).z() > 6, "crossing is separated in depth");
        System.out.println("Hypercore: state gates, clock, mesh samples, projection bounds and phase crossing OK");
    }

    private static void clear(byte[][][] grid, P p, float width) {
        for (float dx : new float[] { -width, width }) for (float dy : new float[] { -width, width })
            for (float dz : new float[] { -width, width }) {
                int id = grid[(int) Math.floor(22 + p.z() + dz)][(int) Math.floor(11 + p.y() + dy)][(int) Math
                        .floor(22 + p.x() + dx)];
                check(id == 19 || id == 99, "intersects occupied grid at " + p);
            }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}

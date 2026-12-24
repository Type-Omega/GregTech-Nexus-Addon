package com.raishxn.gtna.common.data.structure;

import java.util.Arrays;

/**
 * // EN: Translates a subpattern's aisle grid by (dx, dy, dz) while keeping the controller anchor cell fixed.
 * // PT: Translada a grade de aisles de um subpattern por (dx, dy, dz) mantendo fixa a célula âncora do Controller.
 * // ZH: 在保持控制器锚点单元格不动的前提下，按 (dx, dy, dz) 平移子结构网格。
 */
public final class Stage2ModuleOffset {

    private Stage2ModuleOffset() {}

    /**
     * Shifts every non-anchor cell by {@code (dx, dy, dz)} inside {@code aisles[z][y].charAt(x)},
     * expanding the bounding box as needed and keeping {@code anchor} at its exact position relative to origin.
     */
    public static String[][] shift(String[][] aisles, char anchor, int dx, int dy, int dz) {
        int nz = aisles.length;
        int ny = aisles[0].length;
        int nx = aisles[0][0].length();

        int ax = -1, ay = -1, az = -1;
        for (int z = 0; z < nz; z++) {
            for (int y = 0; y < ny; y++) {
                int idx = aisles[z][y].indexOf(anchor);
                if (idx >= 0) {
                    ax = idx;
                    ay = y;
                    az = z;
                }
            }
        }
        int minX = Math.min(0, Math.min(dx, ax));
        int minY = Math.min(0, Math.min(dy, ay));
        int minZ = Math.min(0, Math.min(dz, az));
        int maxX = Math.max(nx - 1, Math.max(nx - 1 + dx, ax));
        int maxY = Math.max(ny - 1, Math.max(ny - 1 + dy, ay));
        int maxZ = Math.max(nz - 1, Math.max(nz - 1 + dz, az));

        int onx = maxX - minX + 1;
        int ony = maxY - minY + 1;
        int onz = maxZ - minZ + 1;

        char[][][] out = new char[onz][ony][onx];
        for (int z = 0; z < onz; z++) {
            for (int y = 0; y < ony; y++) {
                Arrays.fill(out[z][y], ' ');
            }
        }
        for (int z = 0; z < nz; z++) {
            for (int y = 0; y < ny; y++) {
                String row = aisles[z][y];
                for (int x = 0; x < nx; x++) {
                    char c = row.charAt(x);
                    if (c == ' ' || c == anchor) continue;
                    out[z + dz - minZ][y + dy - minY][x + dx - minX] = c;
                }
            }
        }
        if (ax >= 0) {
            out[az - minZ][ay - minY][ax - minX] = anchor;
        }
        String[][] res = new String[onz][ony];
        for (int z = 0; z < onz; z++) {
            for (int y = 0; y < ony; y++) {
                res[z][y] = new String(out[z][y]);
            }
        }
        return res;
    }
}

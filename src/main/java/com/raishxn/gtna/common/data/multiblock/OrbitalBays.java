package com.raishxn.gtna.common.data.multiblock;

import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;

import net.minecraft.core.BlockPos;

import com.raishxn.gtna.common.machine.multiblock.energy.MEStorageMachine;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

public final class OrbitalBays {

    public static final int COUNT = 96;
    public static final int DOCK_Y = 2, DOCK_Z = 47;

    public record Socket(BlockPos anchor, int nx, int nz, float side, float lift, float depth, float width) {

        public float x() {
            return anchor.getX() + .5f + nx - nz * side;
        }

        public float y() {
            return anchor.getY() + 1 + lift;
        }

        public float z() {
            return anchor.getZ() + .5f + nz + nx * side;
        }
    }

    private static final List<Socket> ANCHORS = read();

    private OrbitalBays() {}

    public static BlockPos anchor(int bay) {
        return ANCHORS.get(bay).anchor();
    }

    public static Socket socket(int bay) {
        return ANCHORS.get(bay);
    }

    public static BlockPos world(MEStorageMachine machine, int x, int y, int z) {
        return RelativeDirection.offsetPos(machine.getPos(), machine.getFrontFacing(), machine.getUpwardsFacing(),
                machine.isFlipped(), y - DOCK_Y, x, z - DOCK_Z);
    }

    private static List<Socket> read() {
        var stream = Objects.requireNonNull(OrbitalBays.class.getResourceAsStream("/pattern/me_orbital_bays.txt"));
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.US_ASCII))) {
            var bays = reader.lines().map(line -> {
                String[] xyz = line.split(" ");
                return new Socket(new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]),
                        Integer.parseInt(xyz[2])), Integer.parseInt(xyz[3]), Integer.parseInt(xyz[4]),
                        Integer.parseInt(xyz[5]) / 100f, Integer.parseInt(xyz[6]) / 100f,
                        Integer.parseInt(xyz[7]) / 100f, Integer.parseInt(xyz[8]) / 100f);
            }).toList();
            if (bays.size() != COUNT) throw new IllegalStateException("Invalid orbital bay count " + bays.size());
            return bays;
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Unreadable orbital bay layout", e);
        }
    }
}

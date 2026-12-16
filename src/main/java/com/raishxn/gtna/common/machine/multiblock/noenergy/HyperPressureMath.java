package com.raishxn.gtna.common.machine.multiblock.noenergy;

/**
 * // EN: Rankine supercritical boiler thermodynamics and pressure-vessel safety math for {@link HyperPressureReactor}.
 * // PT: Termodinâmica de caldeira supercrítica Rankine e segurança de vaso de pressão para o
 * {@link HyperPressureReactor}.
 * // ZH: {@link HyperPressureReactor} 的朗肯超临界锅炉热力学与压力容器安全计算。
 */
public final class HyperPressureMath {

    public static final double P_AMBIENT = 0.1;
    public static final double P_BOOST_START = 15.0;
    public static final double P_CRIT = 22.1;
    public static final double P_SWEET_MIN = 24.0;
    public static final double P_SWEET_MAX = 29.0;
    public static final double P_SAFE_MAX = 30.0;
    public static final double P_BLOWOFF = 30.0;
    public static final double P_RUPTURE = 35.0;
    public static final double MAX_OUTPUT_BOOST = 4.0;
    public static final double MIN_DURATION_FACTOR = 0.5;
    public static final int RUPTURE_COOLDOWN_TICKS = 200;

    private HyperPressureMath() {}

    public record StepResult(double pressureMPa, boolean blowOff, boolean ruptured) {}

    public enum Zone {
        AMBIENT,
        RAMPING,
        SWEET_SPOT,
        BLOWOFF,
        RUPTURED
    }

    /**
     * Rankine superheat output multiplier: 1.0x below 15 MPa, ramping smoothly up to 4.0x in the 24–29 MPa sweet
     * spot.
     */
    public static double outputMultiplier(double pressureMPa) {
        if (pressureMPa < P_BOOST_START) return 1.0;
        double clamped = Math.min(pressureMPa, P_SAFE_MAX);
        double raw = 0.75 * (1.0 - Math.exp(-pressureMPa / 10.0)) *
                (1.0 + 3.2 * Math.pow(clamped / P_CRIT, 2.0));
        return Math.min(MAX_OUTPUT_BOOST, Math.max(1.0, raw));
    }

    /** Duration multiplier: 1.0x below 15 MPa, down to 0.5x (2x speed) at 28+ MPa. */
    public static double durationMultiplier(double pressureMPa) {
        if (pressureMPa < P_BOOST_START) return 1.0;
        double t = Math.min(1.0, (pressureMPa - P_BOOST_START) / (28.0 - P_BOOST_START));
        return Math.max(MIN_DURATION_FACTOR, 1.0 - 0.5 * t);
    }

    /** Comparator redstone signal (0..15) proportional to pressure against the 30 MPa casing limit. */
    public static int redstoneSignal(double pressureMPa) {
        return Math.max(0, Math.min(15, (int) Math.floor((pressureMPa / P_SAFE_MAX) * 15.0)));
    }

    public static Zone zone(double pressureMPa, int ruptureCooldownTicks) {
        if (ruptureCooldownTicks > 0) return Zone.RUPTURED;
        if (pressureMPa >= P_BLOWOFF) return Zone.BLOWOFF;
        if (pressureMPa >= P_SWEET_MIN && pressureMPa <= P_SWEET_MAX) return Zone.SWEET_SPOT;
        if (pressureMPa >= P_BOOST_START) return Zone.RAMPING;
        return Zone.AMBIENT;
    }

    /** Advances chamber pressure by one second (20 ticks). */
    public static StepResult stepSecond(double pressureMPa, boolean active, boolean compact, boolean venting) {
        double delta = active ? (compact ? 1.6 : 0.8) : -0.6;
        if (venting) delta -= 2.5;
        boolean blowOff = !venting && pressureMPa >= P_BLOWOFF;
        if (blowOff) delta -= 1.2;

        double next = Math.max(P_AMBIENT, pressureMPa + delta);
        if (next >= P_RUPTURE) {
            return new StepResult(P_AMBIENT, false, true);
        }
        return new StepResult(next, blowOff, false);
    }
}

package com.raishxn.gtna.common.machine.multiblock.part.steam;

import java.math.BigInteger;

public final class SteamShareArithmeticTest {

    private SteamShareArithmeticTest() {}

    public static void main(String[] args) {
        for (long balance : new long[] { 0, 1, 2, 1000, Long.MAX_VALUE - 1, Long.MAX_VALUE }) {
            for (int count : new int[] { 0, 1, 2, 3, 16, 128, Integer.MAX_VALUE }) {
                long divisor = Math.max(1, count);
                long expected = BigInteger.valueOf(balance).add(BigInteger.valueOf(divisor - 1))
                        .divide(BigInteger.valueOf(divisor)).longValueExact();
                if (SteamPullMath.fairShare(balance, count) != expected) {
                    throw new AssertionError("balance=" + balance + ", count=" + count + ", expected=" + expected);
                }
            }
        }
    }
}

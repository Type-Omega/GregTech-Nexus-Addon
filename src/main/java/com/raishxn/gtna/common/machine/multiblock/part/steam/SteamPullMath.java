package com.raishxn.gtna.common.machine.multiblock.part.steam;

final class SteamPullMath {

    private SteamPullMath() {}

    // EN: Compute the ceiling without overflowing the signed pool at Long.MAX_VALUE.
    // PT: Calcule o teto sem estourar o saldo com sinal em Long.MAX_VALUE.
    // ZH: 上取整时避免有符号蒸汽余额在 Long.MAX_VALUE 处溢出。
    static long fairShare(long balance, int inputs) {
        return balance <= 0 ? 0 : 1 + (balance - 1) / Math.max(1, inputs);
    }
}

package com.raishxn.gtna.common.machine.trait;

/**
 * Decides when a threaded machine with a free thread searches for recipes. A search runs at once after any input or
 * output change; while nothing changes, failed searches back off 1, 2, 4 ... up to {@link #MAX_BACKOFF} ticks.
 */
final class ThreadSearchThrottle {

    // EN: 40 ticks (2 s) bounds the delay for changes GTCEu does not notify (wireless energy, recipe conditions).
    // PT: 40 ticks (2 s) limitam o atraso para mudanças que o GTCEu não avisa (energia sem fio, condições de receita).
    // ZH: 40 tick（2 秒）限制了 GTCEu 不会通知的变化（无线能量、配方条件）的最大延迟。
    static final int MAX_BACKOFF = 40;

    private boolean dirty = true;
    private int backoff = 1;
    private int cooldown;
    private long searchCount;

    void markDirty() {
        dirty = true;
        cooldown = 0;
    }

    boolean shouldSearch() {
        if (dirty) return true;
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        return true;
    }

    void onSearched(boolean started) {
        searchCount++;
        dirty = false;
        if (started) {
            backoff = 1;
            cooldown = 0;
        } else {
            backoff = Math.min(backoff * 2, MAX_BACKOFF);
            cooldown = backoff;
        }
    }

    long getSearchCount() {
        return searchCount;
    }
}

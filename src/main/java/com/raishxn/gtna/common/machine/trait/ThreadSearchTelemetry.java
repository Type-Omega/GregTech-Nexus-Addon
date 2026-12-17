package com.raishxn.gtna.common.machine.trait;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Lightweight, opt-in telemetry for {@link ThreadRecipeSearch}.
 * Disabled by default; enable with {@code -Dgtna.telemetry.threadSearch=true}.
 */
final class ThreadSearchTelemetry {

    private static final Logger LOGGER = LoggerFactory.getLogger("gtna-telemetry");
    private static volatile boolean enabled = Boolean.getBoolean("gtna.telemetry.threadSearch");

    private static final LongAdder CALLS = new LongAdder();
    private static final LongAdder BUFFER_HITS = new LongAdder();
    private static final LongAdder FALLBACK_SEARCHES = new LongAdder();
    private static final LongAdder FALLBACK_FOUND = new LongAdder();
    private static final AtomicLong MAX_CANDIDATES = new AtomicLong();
    private static final LongAdder SIZE_0 = new LongAdder();
    private static final LongAdder SIZE_1_TO_4 = new LongAdder();
    private static final LongAdder SIZE_5_TO_16 = new LongAdder();
    private static final LongAdder SIZE_17_PLUS = new LongAdder();

    record Snapshot(
                    long calls,
                    long bufferHits,
                    long fallbackSearches,
                    long fallbackFound,
                    long maxCandidates,
                    long size0,
                    long size1to4,
                    long size5to16,
                    long size17Plus) {}

    private ThreadSearchTelemetry() {}

    static boolean isEnabled() {
        return enabled;
    }

    static void setEnabledForTest(boolean value) {
        enabled = value;
    }

    static void recordCall(int bufferHits, int fallbackSearches, int fallbackFound, int totalCandidates) {
        if (!enabled) return;
        // EN: Track buffer hit-rate and candidate list histogram to verify whether linear containsRecipe ever
        // bottlenecks.
        // PT: Registra taxa de acerto do buffer e histograma de candidatos para provar se containsRecipe linear é
        // gargalo.
        // ZH: 记录缓冲命中率与候选列表直方图，以验证线性 containsRecipe 是否构成瓶颈。
        CALLS.increment();
        BUFFER_HITS.add(bufferHits);
        FALLBACK_SEARCHES.add(fallbackSearches);
        FALLBACK_FOUND.add(fallbackFound);
        MAX_CANDIDATES.accumulateAndGet(totalCandidates, Math::max);
        if (totalCandidates == 0) {
            SIZE_0.increment();
        } else if (totalCandidates <= 4) {
            SIZE_1_TO_4.increment();
        } else if (totalCandidates <= 16) {
            SIZE_5_TO_16.increment();
        } else {
            SIZE_17_PLUS.increment();
        }
        long n = CALLS.sum();
        if (n % 5000 == 0) {
            Snapshot s = snapshot();
            LOGGER.info(
                    "ThreadSearchTelemetry calls={} bufferHits={} fallbackSearches={} fallbackFound={} maxCandidates={} buckets=[{},{},{},{}]",
                    s.calls(),
                    s.bufferHits(),
                    s.fallbackSearches(),
                    s.fallbackFound(),
                    s.maxCandidates(),
                    s.size0(),
                    s.size1to4(),
                    s.size5to16(),
                    s.size17Plus());
        }
    }

    static Snapshot snapshot() {
        return new Snapshot(
                CALLS.sum(),
                BUFFER_HITS.sum(),
                FALLBACK_SEARCHES.sum(),
                FALLBACK_FOUND.sum(),
                MAX_CANDIDATES.get(),
                SIZE_0.sum(),
                SIZE_1_TO_4.sum(),
                SIZE_5_TO_16.sum(),
                SIZE_17_PLUS.sum());
    }

    static void reset() {
        CALLS.reset();
        BUFFER_HITS.reset();
        FALLBACK_SEARCHES.reset();
        FALLBACK_FOUND.reset();
        MAX_CANDIDATES.set(0);
        SIZE_0.reset();
        SIZE_1_TO_4.reset();
        SIZE_5_TO_16.reset();
        SIZE_17_PLUS.reset();
    }
}

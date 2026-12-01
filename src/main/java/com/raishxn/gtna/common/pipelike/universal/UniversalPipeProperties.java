package com.raishxn.gtna.common.pipelike.universal;

/** Per-second throughput of one Universal Pipe: items, and fluid in mB. */
public record UniversalPipeProperties(long itemsPerSecond, long fluidPerSecond) {

    public static final UniversalPipeProperties NONE = new UniversalPipeProperties(0, 0);
}

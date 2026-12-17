package com.techoptimizer.api;

/**
 * Visual Level-of-Detail tiers for client-side BlockEntity and animation rendering.
 * Never affects server-side or client-side simulation/logic ticks.
 */
public enum LodLevel {
    /** Full detail: rendered every frame/tick with full animations and particles. */
    LOD0(0, 1, true, true, true),
    /** Medium detail: reduced visual update frequency, full geometry, reduced particles. */
    LOD1(1, 2, true, true, false),
    /** Low detail: simplified/throttled visual updates, no particles or complex animations. */
    LOD2(2, 5, true, false, false),
    /** Minimal detail: heavily throttled visual updates, static/minimal representation. */
    LOD3(3, 15, true, false, false),
    /** Visually suspended: skipped from BlockEntity extraction/submission while out of range or occluded. */
    SUSPENDED(4, 40, false, false, false);

    private final int tier;
    private final int defaultIntervalTicks;
    private final boolean renderBlockEntity;
    private final boolean renderAnimations;
    private final boolean renderParticles;

    LodLevel(
        int tier,
        int defaultIntervalTicks,
        boolean renderBlockEntity,
        boolean renderAnimations,
        boolean renderParticles
    ) {
        this.tier = tier;
        this.defaultIntervalTicks = defaultIntervalTicks;
        this.renderBlockEntity = renderBlockEntity;
        this.renderAnimations = renderAnimations;
        this.renderParticles = renderParticles;
    }

    public int getTier() {
        return tier;
    }

    public int getDefaultIntervalTicks() {
        return defaultIntervalTicks;
    }

    public boolean shouldRenderBlockEntity() {
        return renderBlockEntity;
    }

    public boolean shouldRenderAnimations() {
        return renderAnimations;
    }

    public boolean shouldRenderParticles() {
        return renderParticles;
    }
}

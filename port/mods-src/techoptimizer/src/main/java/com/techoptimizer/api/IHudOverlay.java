package com.techoptimizer.api;

/**
 * Client-side HUD overlay controller for debug telemetry.
 */
public interface IHudOverlay {
    boolean isVisible();

    void setVisible(boolean visible);

    void toggleVisible();
}

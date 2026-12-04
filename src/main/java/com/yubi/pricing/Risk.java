package com.yubi.pricing;

/**
 * Sensitivity to yield. Durations are in years.
 * dv01 is the fall in dirty price when the yield rises by 0.01 percentage points.
 */
public record Risk(double macaulayDuration, double modifiedDuration, double convexity, double dv01) {
}

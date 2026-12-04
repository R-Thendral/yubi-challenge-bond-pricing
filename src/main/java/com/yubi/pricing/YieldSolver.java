package com.yubi.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Finds the yield that gives a quoted clean price.
 * Uses Newton's method for speed and falls back to bisection, so the answer stays inside a known range.
 */
public final class YieldSolver {
    private static final int MAX_STEPS = 200;
    private static final double TOLERANCE = 1e-12;
    private static final double HIGHEST_YIELD = 1e6;
    private final DayCount dayCount;

    public YieldSolver(DayCount dayCount) {
        this.dayCount = dayCount;
    }

    public double yieldFromCleanPrice(Bond bond, LocalDate settlement, BigDecimal cleanPrice) {
        if (cleanPrice.signum() <= 0) {
            throw new IllegalArgumentException("price must be positive");
        }
        Valuation v = Valuation.of(bond, settlement, dayCount);
        if (!v.dependsOnYield()) {
            throw new IllegalArgumentException("no time left to discount, so the yield is undefined");
        }
        double target = cleanPrice.doubleValue() + v.accrued;

        // Price falls as yield rises, so keep: price(low) >= target >= price(high).
        double low = v.lowestYield();
        double high = 1.0;
        while (v.dirty(high) > target && high < HIGHEST_YIELD) {
            high *= 2;
        }
        if (v.dirty(low) < target || v.dirty(high) > target) {
            throw new IllegalArgumentException("price is outside the range of yields searched");
        }

        double guess = bond.couponRate().doubleValue();
        double lastMove = high - low;
        for (int step = 0; step < MAX_STEPS; step++) {
            double error = v.dirty(guess) - target;
            if (error == 0) {
                return guess;
            }
            if (error > 0) {
                low = guess;
            } else {
                high = guess;
            }
            double next = guess - error / v.slope(guess);
            // Reject Newton if it leaves the range or is shrinking too slowly.
            if (!(next > low && next < high) || Math.abs(next - guess) > lastMove / 2) {
                next = low + (high - low) / 2;
            }
            lastMove = Math.abs(next - guess);
            guess = next;
            if (lastMove < TOLERANCE) {
                return guess;
            }
        }
        throw new IllegalStateException("yield search did not converge");
    }
}

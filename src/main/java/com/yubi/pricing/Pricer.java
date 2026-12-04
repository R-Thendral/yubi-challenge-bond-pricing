package com.yubi.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Prices a bond from a yield. No changing state: the same inputs always give the same output. */
public final class Pricer {
    private static final int SCALE = 6;
    private final DayCount dayCount;

    public Pricer(DayCount dayCount) {
        this.dayCount = dayCount;
    }

    public Price price(Bond bond, LocalDate settlement, double annualYield) {
        requireValidYield(bond, annualYield);
        Valuation v = Valuation.of(bond, settlement, dayCount);
        return toPrice(v.dirty(annualYield), v.accrued);
    }

    /** Prices from market zero rates, plus a spread for the issuer's extra risk. */
    public Price priceOnCurve(Bond bond, LocalDate settlement, ZeroCurve curve, double spread) {
        Valuation v = Valuation.of(bond, settlement, dayCount);
        return toPrice(v.dirtyOnCurve(curve, spread), v.accrued);
    }

    public Risk risk(Bond bond, LocalDate settlement, double annualYield) {
        requireValidYield(bond, annualYield);
        Valuation v = Valuation.of(bond, settlement, dayCount);
        double dirty = v.dirty(annualYield);
        double modified = -v.slope(annualYield) / dirty;
        double macaulay = modified * (1 + annualYield / bond.paymentsPerYear());
        double convexity = v.curvature(annualYield) / dirty;
        if (!Double.isFinite(modified) || !Double.isFinite(convexity)) {
            throw new IllegalArgumentException("risk cannot be represented at this yield");
        }
        return new Risk(macaulay, modified, convexity, modified * dirty * 0.0001);
    }

    private static void requireValidYield(Bond bond, double annualYield) {
        double base = 1.0 + annualYield / bond.paymentsPerYear();
        if (!Double.isFinite(base) || base <= 0) {
            throw new IllegalArgumentException("yield is out of range");
        }
    }

    private static Price toPrice(double value, double accruedValue) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("price is too large to represent at this yield");
        }
        BigDecimal dirty = round(value);
        BigDecimal accrued = round(accruedValue);
        return new Price(dirty, accrued, dirty.subtract(accrued));
    }

    private static BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(SCALE, RoundingMode.HALF_EVEN);
    }
}

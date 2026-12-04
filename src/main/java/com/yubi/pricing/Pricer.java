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
        double base = 1.0 + annualYield / bond.paymentsPerYear();
        if (!Double.isFinite(base) || base <= 0) {
            throw new IllegalArgumentException("yield is out of range");
        }
        Valuation v = Valuation.of(bond, settlement, dayCount);
        double value = v.dirty(annualYield);
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("price is too large to represent at this yield");
        }
        BigDecimal dirty = round(value);
        BigDecimal accrued = round(v.accrued);
        return new Price(dirty, accrued, dirty.subtract(accrued));
    }

    private static BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(SCALE, RoundingMode.HALF_EVEN);
    }
}

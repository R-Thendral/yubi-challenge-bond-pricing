package com.yubi.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** The term sheet. couponRate 0.10 means 10% a year. */
public record Bond(BigDecimal faceValue, BigDecimal couponRate, int paymentsPerYear,
                   LocalDate issueDate, LocalDate maturityDate) {
    public Bond {
        Objects.requireNonNull(faceValue);
        Objects.requireNonNull(couponRate);
        Objects.requireNonNull(issueDate);
        Objects.requireNonNull(maturityDate);
        if (faceValue.signum() <= 0) {
            throw new IllegalArgumentException("face value must be positive");
        }
        if (couponRate.signum() < 0) {
            throw new IllegalArgumentException("coupon rate cannot be negative");
        }
        if (paymentsPerYear != 1 && paymentsPerYear != 2
                && paymentsPerYear != 4 && paymentsPerYear != 12) {
            throw new IllegalArgumentException("payments per year must be 1, 2, 4 or 12");
        }
        if (!maturityDate.isAfter(issueDate)) {
            throw new IllegalArgumentException("maturity must be after issue");
        }
    }
}

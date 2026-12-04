package com.yubi.pricing;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Builds coupon dates by stepping backwards from maturity. */
public final class Schedule {
    private Schedule() {
    }

    public static List<CashFlow> of(Bond bond) {
        int step = 12 / bond.paymentsPerYear();
        BigDecimal coupon = bond.faceValue().multiply(bond.couponRate())
                .divide(BigDecimal.valueOf(bond.paymentsPerYear()), MathContext.DECIMAL128);
        boolean endOfMonth = isMonthEnd(bond.maturityDate());

        List<CashFlow> flows = new ArrayList<>();
        LocalDate end = bond.maturityDate();
        for (int i = 1; end.isAfter(bond.issueDate()); i++) {
            // Always step from maturity, so a short month cannot shift later dates.
            LocalDate start = bond.maturityDate().minusMonths((long) i * step);
            if (endOfMonth) {
                start = start.withDayOfMonth(start.lengthOfMonth());
            }
            if (start.isBefore(bond.issueDate())) {
                throw new IllegalArgumentException("irregular first coupon is not supported yet");
            }
            BigDecimal principal = end.equals(bond.maturityDate()) ? bond.faceValue() : BigDecimal.ZERO;
            flows.add(new CashFlow(start, end, coupon, principal));
            end = start;
        }
        Collections.reverse(flows);
        return List.copyOf(flows);
    }

    private static boolean isMonthEnd(LocalDate date) {
        return date.getDayOfMonth() == date.lengthOfMonth();
    }
}

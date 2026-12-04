package com.yubi.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One coupon period and what is paid at its end. */
public record CashFlow(LocalDate periodStart, LocalDate paymentDate,
                       BigDecimal coupon, BigDecimal principal) {
    public BigDecimal total() {
        return coupon.add(principal);
    }
}

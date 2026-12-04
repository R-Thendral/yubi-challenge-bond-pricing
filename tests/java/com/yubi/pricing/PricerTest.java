package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricerTest {
    private final Pricer pricer = new Pricer(new Thirty360());
    private final LocalDate issue = LocalDate.of(2026, 1, 1);

    private Bond annual() {
        return new Bond(new BigDecimal("100"), new BigDecimal("0.10"), 1, issue, LocalDate.of(2028, 1, 1));
    }

    @Test
    void matchesHandCalculation() {
        // 10/1.08 + 110/1.08^2
        assertEquals(new BigDecimal("103.566529"), pricer.price(annual(), issue, 0.08).dirty());
    }

    @Test
    void pricesAtParWhenYieldEqualsCoupon() {
        assertEquals(new BigDecimal("100.000000"), pricer.price(annual(), issue, 0.10).clean());
    }

    @Test
    void priceFallsAsYieldRises() {
        BigDecimal previous = null;
        for (int bp = -200; bp <= 3000; bp += 25) {
            BigDecimal price = pricer.price(annual(), issue, bp / 10_000.0).dirty();
            if (previous != null) {
                assertTrue(price.compareTo(previous) < 0, "not decreasing at " + bp + " bp");
            }
            previous = price;
        }
    }

    @Test
    void accruesHalfACouponAtMidYear() {
        Price p = pricer.price(annual(), LocalDate.of(2026, 7, 1), 0.08);
        assertEquals(new BigDecimal("5.000000"), p.accrued());
        assertEquals(p.dirty(), p.clean().add(p.accrued()));
    }

    @Test
    void monthEndDatesStayAtMonthEndThroughLeapYears() {
        Bond bond = new Bond(new BigDecimal("100"), new BigDecimal("0.08"), 2,
                LocalDate.of(2027, 2, 28), LocalDate.of(2029, 2, 28));
        List<LocalDate> dates = Schedule.of(bond).stream().map(CashFlow::paymentDate).toList();
        assertEquals(List.of(LocalDate.of(2027, 8, 31), LocalDate.of(2028, 2, 29),
                LocalDate.of(2028, 8, 31), LocalDate.of(2029, 2, 28)), dates);
    }

    @Test
    void rejectsSettlementAtMaturity() {
        assertThrows(IllegalArgumentException.class,
                () -> pricer.price(annual(), annual().maturityDate(), 0.08));
    }
}

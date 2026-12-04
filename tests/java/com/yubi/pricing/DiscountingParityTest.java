package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DiscountingParityTest {

    /** The fast loop must agree with the plain textbook formula, one pow per payment. */
    @Test
    void fastDiscountingMatchesDirectFormula() {
        for (PricingRequest r : Benchmark.randomRequests(5_000, 5)) {
            Bond bond = r.bond();
            int f = bond.paymentsPerYear();
            var flows = Schedule.of(bond).stream().filter(c -> c.paymentDate().isAfter(r.settlement())).toList();
            var current = flows.get(0);
            double elapsed = r.dayCount().elapsedShare(
                    current.periodStart(), r.settlement(), current.paymentDate(), f);
            double direct = 0;
            for (int i = 0; i < flows.size(); i++) {
                direct += flows.get(i).total().doubleValue() / StrictMath.pow(1 + r.annualYield() / f, 1 - elapsed + i);
            }
            double fast = Valuation.of(bond, r.settlement(), r.dayCount()).dirty(r.annualYield());
            assertEquals(direct, fast, direct * 1e-12, r.toString());
        }
    }
}

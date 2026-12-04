package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class YieldSolverTest {
    private final List<DayCount> conventions = List.of(new Thirty360(), new Actual365Fixed(), new ActualActualIcma());
    private final Bond annual = new Bond(new BigDecimal("100"), new BigDecimal("0.10"), 1,
            LocalDate.of(2026, 1, 1), LocalDate.of(2028, 1, 1));

    @Test
    void recoversKnownYield() {
        double y = new YieldSolver(new Thirty360())
                .yieldFromCleanPrice(annual, annual.issueDate(), new BigDecimal("96.619898"));
        assertEquals(0.12, y, 1e-7);
    }

    @Test
    void handlesNegativeAndVeryHighYields() {
        YieldSolver solver = new YieldSolver(new Thirty360());
        Pricer pricer = new Pricer(new Thirty360());
        for (double expected : new double[] {-0.05, 0.0, 2.5}) {
            BigDecimal clean = pricer.price(annual, annual.issueDate(), expected).clean();
            assertEquals(expected, solver.yieldFromCleanPrice(annual, annual.issueDate(), clean), 1e-6);
        }
    }

    @Test
    void priceToYieldRoundTripsOnRandomBonds() {
        Random random = new Random(42);
        int[] frequencies = {1, 2, 4, 12};
        for (int n = 0; n < 3000; n++) {
            int f = frequencies[random.nextInt(frequencies.length)];
            LocalDate issue = LocalDate.of(2020, 1, 1).plusDays(random.nextInt(2000));
            issue = issue.withDayOfMonth(Math.min(issue.getDayOfMonth(), 27));
            LocalDate maturity = issue.plusYears(2 + random.nextInt(20));
            Bond bond = new Bond(new BigDecimal("100"), BigDecimal.valueOf(random.nextInt(1500), 4), f, issue, maturity);
            // Leave at least a year, so a 6-decimal price still pins down the yield.
            LocalDate settlement = issue.plusDays(random.nextInt(300));
            double expected = -0.02 + random.nextDouble() * 0.30;
            DayCount dayCount = conventions.get(n % conventions.size());

            BigDecimal clean = new Pricer(dayCount).price(bond, settlement, expected).clean();
            double solved = new YieldSolver(dayCount).yieldFromCleanPrice(bond, settlement, clean);

            assertEquals(expected, solved, 1e-6, bond + " settled " + settlement);
        }
    }

    @Test
    void rejectsImpossiblePrices() {
        YieldSolver solver = new YieldSolver(new Thirty360());
        assertThrows(IllegalArgumentException.class,
                () -> solver.yieldFromCleanPrice(annual, annual.issueDate(), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> solver.yieldFromCleanPrice(annual, annual.issueDate(), new BigDecimal("1e12")));
    }

    @Test
    void rejectsSettlementWithNothingLeftToDiscount() {
        Bond bond = new Bond(new BigDecimal("100"), new BigDecimal("0.10"), 1,
                LocalDate.of(2026, 1, 31), LocalDate.of(2027, 1, 31));
        assertThrows(IllegalArgumentException.class, () -> new YieldSolver(new Thirty360())
                .yieldFromCleanPrice(bond, LocalDate.of(2027, 1, 30), new BigDecimal("100")));
    }
}

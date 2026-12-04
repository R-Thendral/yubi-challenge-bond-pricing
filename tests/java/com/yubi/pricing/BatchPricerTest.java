package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BatchPricerTest {

    @Test
    void anyThreadCountGivesIdenticalResultsInOrder() {
        List<PricingRequest> requests = Benchmark.randomRequests(20_000, 99);
        List<PricingResult> expected = requests.stream().map(BatchPricer::priceOne).toList();
        for (int threads : new int[] {1, 3, 8, 32}) {
            try (BatchPricer pricer = new BatchPricer(threads)) {
                assertEquals(expected, pricer.priceAll(requests), "threads " + threads);
            }
        }
    }

    @Test
    void invariantsHoldOnRandomBonds() {
        for (PricingRequest r : Benchmark.randomRequests(20_000, 7)) {
            PricingResult result = BatchPricer.priceOne(r);
            assertNull(result.error(), r.toString());
            Price p = result.price();
            assertTrue(p.dirty().signum() > 0, r.toString());
            assertTrue(p.accrued().signum() >= 0, r.toString());
            assertEquals(p.dirty(), p.clean().add(p.accrued()));
        }
    }

    @Test
    void oneBadBondDoesNotStopTheBatch() {
        List<PricingRequest> requests = new ArrayList<>(Benchmark.randomRequests(100, 3));
        PricingRequest first = requests.get(0);
        requests.set(50, new PricingRequest("bad", first.bond(), first.settlement(), Double.NaN, first.dayCount()));
        try (BatchPricer pricer = new BatchPricer(4)) {
            List<PricingResult> results = pricer.priceAll(requests);
            assertNotNull(results.get(50).error());
            assertEquals(99, results.stream().filter(r -> r.error() == null).count());
        }
    }

    @Test
    void emptyBatchIsAllowed() {
        try (BatchPricer pricer = new BatchPricer(2)) {
            assertEquals(List.of(), pricer.priceAll(List.of()));
        }
    }

    @Test
    void fileKeepsRowOrderAndReportsBadRows() {
        String file = """
                id,face,coupon,paymentsPerYear,issue,maturity,settlement,dayCount,yield
                A,100,0.10,1,2026-01-01,2028-01-01,2026-01-01,30/360,0.08
                broken,row
                B,100,0.10,1,2026-01-01,2028-01-01,2026-01-01,30/360,0.10
                """;
        try (BatchPricer pricer = new BatchPricer(2)) {
            List<PricingResult> results = BondFile.price(new StringReader(file), pricer);
            assertEquals(List.of("A", "line 3", "B"), results.stream().map(PricingResult::id).toList());
            assertEquals(new BigDecimal("103.566529"), results.get(0).price().dirty());
            assertNotNull(results.get(1).error());
        }
    }

    @Test
    void rejectsAbsurdTermSheets() {
        LocalDate issue = LocalDate.of(2026, 1, 1);
        assertThrows(IllegalArgumentException.class,
                () -> new Bond(new BigDecimal("1e100"), BigDecimal.ZERO, 1, issue, issue.plusYears(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new Bond(BigDecimal.ONE, BigDecimal.ZERO, 12, issue, issue.plusYears(5000)));
    }
}

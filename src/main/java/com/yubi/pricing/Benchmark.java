package com.yubi.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;

/** Measures throughput by thread count and single-price latency, on random synthetic bonds. */
public final class Benchmark {
    private static final long GLOBAL_WARMUP_NANOS = 10_000_000_000L;
    private static final int WARMUP_RUNS = 3;
    private static final int TIMED_RUNS = 7;

    private Benchmark() {
    }

    static List<PricingRequest> randomRequests(int count, long seed) {
        Random random = new Random(seed);
        List<DayCount> counts = List.of(new Thirty360(), new Actual365Fixed(), new ActualActualIcma());
        int[] frequencies = {1, 2, 4, 12};
        List<PricingRequest> requests = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            LocalDate issue = LocalDate.of(2020 + random.nextInt(6), 1 + random.nextInt(12), 1 + random.nextInt(27));
            Bond bond = new Bond(new BigDecimal("100"), BigDecimal.valueOf(random.nextInt(1500), 4),
                    frequencies[random.nextInt(frequencies.length)], issue, issue.plusYears(1 + random.nextInt(30)));
            requests.add(new PricingRequest("R" + i, bond, issue.plusDays(random.nextInt(360)),
                    -0.02 + random.nextDouble() * 0.30, counts.get(random.nextInt(counts.size()))));
        }
        return requests;
    }

    public static void run(int count) {
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.printf("Environment: Java %s, %s %s, %d logical cores, max heap %d MB%n",
                System.getProperty("java.version"), System.getProperty("os.name"), System.getProperty("os.arch"),
                cores, Runtime.getRuntime().maxMemory() / (1 << 20));
        System.out.printf("Data: %d random bonds, 1-30 year terms, 1/2/4/12 payments a year, seed 1%n", count);
        List<PricingRequest> requests = randomRequests(count, 1);
        List<PricingResult> expected = requests.stream().map(BatchPricer::priceOne).toList();

        TreeSet<Integer> threadCounts = new TreeSet<>(List.of(1, Math.min(2, cores), Math.min(4, cores), cores));
        // Warm the JIT compiler before any timing, so the first thread count is not penalised.
        try (BatchPricer pricer = new BatchPricer(cores)) {
            long until = System.nanoTime() + GLOBAL_WARMUP_NANOS;
            do {
                pricer.priceAll(requests);
                requests.stream().limit(10_000).forEach(BatchPricer::priceOne);
            } while (System.nanoTime() < until);
        }
        double baseline = 0;
        for (int threads : threadCounts) {
            try (BatchPricer pricer = new BatchPricer(threads)) {
                for (int i = 0; i < WARMUP_RUNS; i++) {
                    pricer.priceAll(requests);
                }
                double[] seconds = new double[TIMED_RUNS];
                for (int i = 0; i < TIMED_RUNS; i++) {
                    long start = System.nanoTime();
                    List<PricingResult> actual = pricer.priceAll(requests);
                    seconds[i] = (System.nanoTime() - start) / 1e9;
                    if (!actual.equals(expected)) {
                        throw new IllegalStateException("parallel results differ from sequential");
                    }
                }
                Arrays.sort(seconds);
                double rate = count / seconds[TIMED_RUNS / 2];
                if (baseline == 0) {
                    baseline = rate;
                }
                System.out.printf("threads %2d: median %,.0f prices/s, range %,.0f-%,.0f, speed-up %.2fx%n",
                        threads, rate, count / seconds[TIMED_RUNS - 1], count / seconds[0], rate / baseline);
            }
        }

        long[] nanos = new long[count];
        for (int i = 0; i < count; i++) {
            long start = System.nanoTime();
            BatchPricer.priceOne(requests.get(i));
            nanos[i] = System.nanoTime() - start;
        }
        Arrays.sort(nanos);
        System.out.printf("single price latency (microseconds): p50 %.1f, p99 %.1f, p99.9 %.1f%n",
                nanos[count / 2] / 1e3, nanos[(int) (count * 0.99)] / 1e3, nanos[(int) (count * 0.999)] / 1e3);
        System.out.println("All parallel results matched the sequential results exactly.");
    }
}

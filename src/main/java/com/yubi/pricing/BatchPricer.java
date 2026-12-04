package com.yubi.pricing;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Prices many bonds on a fixed pool of threads. Results come back in input order.
 * Pricing shares no changing state, so no locks are needed. One bad bond fails alone.
 */
public final class BatchPricer implements AutoCloseable {
    private static final int CHUNKS_PER_THREAD = 8;
    private final int threads;
    private final ExecutorService pool;

    public BatchPricer(int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("need at least one thread");
        }
        this.threads = threads;
        this.pool = Executors.newFixedThreadPool(threads);
    }

    public List<PricingResult> priceAll(List<PricingRequest> requests) {
        int chunk = Math.max(1, requests.size() / (threads * CHUNKS_PER_THREAD));
        List<Callable<List<PricingResult>>> tasks = new ArrayList<>();
        for (int from = 0; from < requests.size(); from += chunk) {
            List<PricingRequest> part = requests.subList(from, Math.min(from + chunk, requests.size()));
            tasks.add(() -> part.stream().map(BatchPricer::priceOne).toList());
        }
        List<PricingResult> results = new ArrayList<>(requests.size());
        try {
            for (Future<List<PricingResult>> done : pool.invokeAll(tasks)) {
                results.addAll(done.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("batch was interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("batch failed", e.getCause());
        }
        return results;
    }

    static PricingResult priceOne(PricingRequest r) {
        try {
            Price price = new Pricer(r.dayCount()).price(r.bond(), r.settlement(), r.annualYield());
            return new PricingResult(r.id(), price, null);
        } catch (RuntimeException e) {
            return PricingResult.failed(r.id(), e.getMessage());
        }
    }

    @Override
    public void close() {
        pool.shutdown();
    }
}

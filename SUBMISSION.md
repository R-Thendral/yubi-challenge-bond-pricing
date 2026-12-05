
Submission Header: Problem 1 - High-Precision Bond Pricing Engine
Candidate Name: Thendral R
Institution & Roll Identifier: College of Engineering, Guindy, Anna University | 2023103614
GitHub Repository Link: https://github.com/R-Thendral/yubi-challenge-bond-pricing
Target Commit Hash: 8ee3fd409b97cc6c3dfdcef9692e1f55769b6504

# 1. Problem Definition
Value a bond from its term sheet, settlement date and market rates, correctly, reproducibly and quickly. Difficulties: calendar conventions, solving yield from price, bad input, and speed without changing results. The brief supplies no demand data.

# 2. Solution Approach with Use Case
1. A user supplies a CSV of bonds.
2. Each row is validated; a bad row reports its error without stopping the batch.
3. The engine builds the coupon schedule, applies the day count and discounts each payment.
4. It returns dirty price, accrued interest and clean price.
5. Through the library API, users can also get yield from price, risk measures and curve-based prices, and fit demand elasticity.

Trade-offs: `double` with `StrictMath` for discounting gives speed and reproducibility but finite precision; cash amounts and rounded results use `BigDecimal` (6 places, half-even). Unsupported structures fail loudly instead of being approximated.

# 3. User Interface
Command line only: `demo`, `batch`, `bench`. Output is CSV-style text.

# 4. System Architecture and Technical Approach
Dirty price = sum of CF_i / (1 + y/f)^(w + i), where f is payments per year and w the fraction of the current period remaining. Clean = dirty - accrued.

- `DayCount` interface with three implementations.
- Schedules step backwards from maturity and preserve month-end dates.
- Payments are one period apart, so one `pow` call is followed by repeated multiplication.
- Yield: Newton's method inside a bracket, with bisection fallback.
- Batch: fixed thread pool, chunked work, ordered results. Pricing shares no changing state, so needs no locks.
- Curve: interpolated zero rates plus spread.
- Elasticity: least squares on ln(quantity) against ln(price), with standard error and R².

Plain Java 21; JUnit for tests.

# 5. Invariants, Concurrency and Edge Conditions
Tested properties:
- Parallel results equal sequential results exactly (1, 3, 8, 32 threads).
- Dirty = clean + accrued.
- Price falls as yield rises (tested range on a reference bond).
- Price to yield round-trips on 3,000 random bonds within 1e-6.
- Fast discounting matches the direct formula within 1e-12 relative on 5,000 bonds.
- Derivatives agree with finite differences.

Edge cases: leap years, month ends, negative and very high yields, impossible prices, settlement at maturity, malformed rows, extreme term sheets, unusable demand data. 32 tests.

## 6. Empirical Benchmarks
Random synthetic bonds (seed 1), 1-30 years, 1/2/4/12 payments a year. Median of 7 timed runs after warm-up. Price only; yield solving and risk are not benchmarked.

Cloud sandbox (Linux, 2 logical cores, Java 21.0.13.1), 200,000 bonds: 70,794 prices/s on 1 thread, 113,899 on 2; single price p50 5.4 µs, p99 101.0 µs, p99.9 139.2 µs.

Laptop (i5-13420H, 16 GB, Windows 11, Java 21.0.12), 200,000 bonds: 12 threads 580,179/s (range 551,326-598,732); p50 4.2 µs, p99 60.0 µs, p99.9 89.2 µs. One thread (69,941/s, range 42,196-120,700) was too unstable to support speed-up ratios.

Optimisation (sandbox, 100,000 bonds): removing the per-payment `pow` raised 1-thread throughput from 45,379/s to 64,950-79,366/s (two runs, short warm-up; approximate).

# 7. Trade-offs and Scalability Limits
- Schedules are rebuilt per request: simple and stateless, but repeated work. Caching would trade memory for speed.
- Batches are held in memory. At 10x data, stream fixed-size chunks with backpressure.
- At 10x throughput, first cut schedule allocation (build only remaining flows), then profile garbage collection, then partition work across stateless instances.
- `double` cannot support six reliable decimals on very large face values; price per 100 and scale, or use higher precision.
- Market data is a static curve; live feeds need versioned immutable snapshots.
- Demand elasticity is fitted on synthetic data. Real price and quantity influence each other, so causal claims need experiments or instrumental variables.
- Unsupported: floating, amortising or callable bonds, irregular coupons, holidays.

# 8. AI Assistance Audit Log
Tool: Claude (Anthropic), configured model `claude-sonnet-5-5`, used to generate code, tests and this draft.

Flaw 1: 30/360 accrued interest divided by the days counted in the period. For 31 Aug 2027 to 29 Feb 2028 that is 179, giving 2.011173 instead of 100 × 8% × 90/360 = 2.000000, although all tests then passed. Diagnosis: 30/360 accrues over a 360-day year. Fix: each convention now returns its accrued share; a regression test covers it.

Flaw 2: the benchmark timed one thread first with little warm-up and reported 2.55x speed-up on two threads. Suspected cause: incomplete JIT compilation during the baseline. Change: 10-second global warm-up. The laptop still showed 5.71x on 4 threads; cause unconfirmed.
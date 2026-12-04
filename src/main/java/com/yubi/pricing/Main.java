package com.yubi.pricing;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class Main {
    private Main() {
    }

    private static final String USAGE = "usage: [demo | batch [file.csv] | bench [count] | all]";

    public static void main(String[] args) throws IOException {
        String mode = args.length == 0 ? "all" : args[0];
        switch (mode) {
            case "demo" -> demo();
            case "batch" -> {
                try (Reader source = args.length > 1
                        ? Files.newBufferedReader(Path.of(args[1])) : resource("bonds.csv")) {
                    batch(source);
                }
            }
            case "bench" -> Benchmark.run(args.length > 1 ? Math.max(1000, Integer.parseInt(args[1])) : 100_000);
            case "all" -> {
                demo();
                System.out.println("\n--- Sample batch ---");
                batch(resource("bonds.csv"));
                System.out.println("\n--- Benchmark ---");
                Benchmark.run(100_000);
            }
            default -> System.out.println(USAGE);
        }
    }

    private static void batch(Reader source) {
        try (BatchPricer pricer = new BatchPricer(Runtime.getRuntime().availableProcessors())) {
            System.out.println("id,dirty,accrued,clean,error");
            for (PricingResult r : BondFile.price(source, pricer)) {
                System.out.println(r.error() == null
                        ? r.id() + "," + r.price().dirty() + "," + r.price().accrued() + "," + r.price().clean() + ","
                        : r.id() + ",,,," + r.error());
            }
        }
    }

    private static void demo() {
        Bond bond = new Bond(new BigDecimal("100"), new BigDecimal("0.10"), 1,
                LocalDate.of(2026, 1, 1), LocalDate.of(2028, 1, 1));
        Pricer pricer = new Pricer(new Thirty360());

        Schedule.of(bond).forEach(f -> System.out.println(f.paymentDate() + " pays " + f.total()));
        System.out.println("At issue:  " + pricer.price(bond, bond.issueDate(), 0.08));
        System.out.println("Mid-year:  " + pricer.price(bond, LocalDate.of(2026, 7, 1), 0.08));

        double solved = new YieldSolver(new Thirty360())
                .yieldFromCleanPrice(bond, bond.issueDate(), new BigDecimal("96.619898"));
        System.out.printf("Yield at a price of 96.619898: %.6f%%%n", solved * 100);

        Risk risk = pricer.risk(bond, bond.issueDate(), 0.08);
        System.out.printf("Risk at 8%%: Macaulay %.4f y, modified %.4f, convexity %.4f, DV01 %.6f%n",
                risk.macaulayDuration(), risk.modifiedDuration(), risk.convexity(), risk.dv01());

        ZeroCurve curve = new ZeroCurve(sample("curve.csv"));
        System.out.println("On sample curve + 1% spread: "
                + pricer.priceOnCurve(bond, bond.issueDate(), curve, 0.01));

        DemandModel demand = DemandModel.fit(sample("demand.csv"));
        System.out.printf("Demand elasticity (synthetic data): %.3f, std error %.3f, R^2 %.3f, n=%d%n",
                demand.elasticity(), demand.standardError(), demand.rSquared(), demand.observations());
    }

    private static List<double[]> sample(String name) {
        return Csv.twoColumns(resource(name));
    }

    private static Reader resource(String name) {
        return new InputStreamReader(
                Objects.requireNonNull(Main.class.getResourceAsStream("/sample/" + name), name),
                StandardCharsets.UTF_8);
    }
}

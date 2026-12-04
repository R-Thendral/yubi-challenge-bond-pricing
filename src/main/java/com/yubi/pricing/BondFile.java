package com.yubi.pricing;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Prices a file of bonds. Columns:
 * id,face,coupon,paymentsPerYear,issue,maturity,settlement,dayCount,yield
 */
public final class BondFile {
    private static final int COLUMNS = 9;

    private BondFile() {
    }

    public static List<PricingResult> price(Reader source, BatchPricer pricer) {
        List<PricingRequest> good = new ArrayList<>();
        List<PricingResult> rows = new ArrayList<>();   // null marks a row still to be priced
        try (BufferedReader reader = new BufferedReader(source)) {
            boolean headerSeen = false;
            int number = 0;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                number++;
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                if (!headerSeen) {
                    headerSeen = true;
                    continue;
                }
                try {
                    good.add(parse(line));
                    rows.add(null);
                } catch (RuntimeException e) {
                    rows.add(PricingResult.failed("line " + number, e.getMessage()));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var priced = pricer.priceAll(good).iterator();
        rows.replaceAll(r -> r == null ? priced.next() : r);
        return rows;
    }

    private static PricingRequest parse(String line) {
        String[] c = line.split(",", -1);
        if (c.length != COLUMNS) {
            throw new IllegalArgumentException("expected " + COLUMNS + " columns");
        }
        for (int i = 0; i < c.length; i++) {
            c[i] = c[i].trim();
        }
        Bond bond = new Bond(new BigDecimal(c[1]), new BigDecimal(c[2]), Integer.parseInt(c[3]),
                LocalDate.parse(c[4]), LocalDate.parse(c[5]));
        return new PricingRequest(c[0], bond, LocalDate.parse(c[6]), Double.parseDouble(c[8]), dayCount(c[7]));
    }

    static DayCount dayCount(String name) {
        return switch (name) {
            case "30/360" -> new Thirty360();
            case "ACT/365F" -> new Actual365Fixed();
            case "ACT/ACT-ICMA" -> new ActualActualIcma();
            default -> throw new IllegalArgumentException("unknown day count: " + name);
        };
    }
}

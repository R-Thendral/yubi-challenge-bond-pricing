package com.yubi.pricing;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/** Reads two-column numeric files: one header line, then rows. Lines starting with # are comments. */
public final class Csv {
    private Csv() {
    }

    public static List<double[]> twoColumns(Reader source) {
        List<double[]> rows = new ArrayList<>();
        boolean headerSeen = false;
        try (BufferedReader reader = new BufferedReader(source)) {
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
                String[] parts = line.split(",", -1);
                if (parts.length != 2) {
                    throw new IllegalArgumentException("line " + number + ": expected 2 columns");
                }
                try {
                    rows.add(new double[] {Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())});
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("line " + number + ": not a number", e);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return rows;
    }
}

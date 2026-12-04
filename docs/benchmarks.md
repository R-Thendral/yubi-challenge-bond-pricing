# Benchmark record (cloud sandbox: Java 21.0.13.1, Linux amd64, 2 logical cores)
100,000 random synthetic bonds, seed 1, median of 7 runs after 3 warm-ups.

| Version | 1 thread | 2 threads |
|---|---|---|
| One StrictMath.pow per payment | 45,379/s | 80,117/s |
| One pow per bond, then multiply (two runs) | 64,950 - 79,366/s | 130,417 - 144,408/s |

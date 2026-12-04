package com.yubi.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Bond bond = new Bond(new BigDecimal("100"), new BigDecimal("0.10"), 1,
                LocalDate.of(2026, 1, 1), LocalDate.of(2028, 1, 1));
        Pricer pricer = new Pricer(new Thirty360());

        Schedule.of(bond).forEach(f -> System.out.println(f.paymentDate() + " pays " + f.total()));
        System.out.println("At issue:  " + pricer.price(bond, bond.issueDate(), 0.08));
        System.out.println("Mid-year:  " + pricer.price(bond, LocalDate.of(2026, 7, 1), 0.08));

        double solved = new YieldSolver(new Thirty360())
                .yieldFromCleanPrice(bond, bond.issueDate(), new BigDecimal("96.619898"));
        System.out.printf("Yield at a price of 96.619898: %.6f%%%n", solved * 100);
    }
}

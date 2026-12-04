package com.yubi.pricing;

import java.time.LocalDate;

/** One unit of work for the batch pricer. */
public record PricingRequest(String id, Bond bond, LocalDate settlement, double annualYield, DayCount dayCount) {
}

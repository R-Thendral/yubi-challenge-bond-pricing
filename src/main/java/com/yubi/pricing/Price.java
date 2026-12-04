package com.yubi.pricing;

import java.math.BigDecimal;

/** dirty = what the buyer pays; clean = dirty minus accrued interest. */
public record Price(BigDecimal dirty, BigDecimal accrued, BigDecimal clean) {
}

package com.yubi.pricing;

/** Exactly one of price and error is set. */
public record PricingResult(String id, Price price, String error) {
    static PricingResult failed(String id, String error) {
        return new PricingResult(id, null, error);
    }
}

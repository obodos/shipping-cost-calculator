package com.example.shipping.model;

import java.math.BigDecimal;

public enum WeightTier {
    UNDER_1KG("2.99"),
    FROM_1KG("4.99"),
    FROM_5KG("8.99");

    private final BigDecimal baseRate;

    WeightTier(String baseRate) {
        this.baseRate = new BigDecimal(baseRate);
    }

    public BigDecimal baseRate() {
        return baseRate;
    }
}

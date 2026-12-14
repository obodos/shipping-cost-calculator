package com.example.shipping.model;

import java.math.BigDecimal;

public enum WeightTier {
    UNDER_1KG("2.99"),
    FROM_1KG("4.99"),
    FROM_5KG("8.99");

    private static final BigDecimal FIVE_KG = new BigDecimal("5");

    private final BigDecimal baseRate;

    WeightTier(String baseRate) {
        this.baseRate = new BigDecimal(baseRate);
    }

    public BigDecimal baseRate() {
        return baseRate;
    }

    public static WeightTier forWeight(BigDecimal weight) {
        if (weight.compareTo(BigDecimal.ONE) < 0) {
            return UNDER_1KG;
        }
        if (weight.compareTo(FIVE_KG) < 0) {
            return FROM_1KG;
        }
        return FROM_5KG;
    }
}

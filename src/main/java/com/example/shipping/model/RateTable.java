package com.example.shipping.model;

import java.math.BigDecimal;
import java.util.Map;

public record RateTable(
        Map<WeightTier, BigDecimal> weightTiers,
        Map<DistanceZone, BigDecimal> zoneMultipliers,
        BigDecimal freeShippingThreshold) {
}

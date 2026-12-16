package com.example.shipping.service;

import com.example.shipping.exception.InvalidOrderTotalException;
import com.example.shipping.exception.InvalidWeightException;
import com.example.shipping.exception.InvalidZoneException;
import com.example.shipping.model.DistanceZone;
import com.example.shipping.model.RateTable;
import com.example.shipping.model.ShippingCost;
import com.example.shipping.model.ShippingRequest;
import com.example.shipping.model.WeightTier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;

@Service
public class ShippingCostService {

    private static final BigDecimal MAX_WEIGHT_KG = new BigDecimal("50");
    private static final BigDecimal ONE_KG = BigDecimal.ONE;
    private static final BigDecimal FIVE_KG = new BigDecimal("5");
    private static final BigDecimal TWENTY_KG = new BigDecimal("20");
    private static final BigDecimal SURCHARGE_PER_KG = new BigDecimal("0.50");
    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("50.00");

    public ShippingCost calculate(ShippingRequest request) {
        validateWeight(request.weightKg());
        validateZone(request.zone());
        validateOrderTotal(request.orderTotal());

        WeightTier tier = tierFor(request.weightKg());
        BigDecimal baseRate = tier.baseRate();

        BigDecimal surcharge = BigDecimal.ZERO.setScale(2);
        if (request.weightKg().compareTo(TWENTY_KG) > 0) {
            surcharge = request.weightKg()
                    .subtract(TWENTY_KG)
                    .multiply(SURCHARGE_PER_KG)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal weightBasedRate = baseRate.add(surcharge).setScale(2, RoundingMode.HALF_UP);
        BigDecimal zonedRate = weightBasedRate
                .multiply(request.zone().multiplier())
                .setScale(2, RoundingMode.HALF_UP);

        boolean freeShipping = (request.zone() == DistanceZone.DOMESTIC || request.zone() == DistanceZone.EUROPEAN)
                && request.orderTotal().compareTo(FREE_SHIPPING_THRESHOLD) >= 0;
        BigDecimal totalCost = freeShipping ? BigDecimal.ZERO.setScale(2) : zonedRate;

        return new ShippingCost(totalCost, new ShippingCost.Breakdown(baseRate, surcharge, zonedRate, freeShipping));
    }

    public RateTable rateTable() {
        Map<WeightTier, BigDecimal> weightTiers = new EnumMap<>(WeightTier.class);
        for (WeightTier tier : WeightTier.values()) {
            weightTiers.put(tier, tier.baseRate());
        }
        Map<DistanceZone, BigDecimal> zoneMultipliers = new EnumMap<>(DistanceZone.class);
        for (DistanceZone zone : DistanceZone.values()) {
            zoneMultipliers.put(zone, zone.multiplier());
        }
        return new RateTable(weightTiers, zoneMultipliers, FREE_SHIPPING_THRESHOLD);
    }

    private WeightTier tierFor(BigDecimal weightKg) {
        if (weightKg.compareTo(ONE_KG) < 0) {
            return WeightTier.UNDER_1KG;
        }
        if (weightKg.compareTo(FIVE_KG) < 0) {
            return WeightTier.FROM_1KG;
        }
        return WeightTier.FROM_5KG;
    }

    private void validateOrderTotal(BigDecimal orderTotal) {
        if (orderTotal == null) {
            throw new InvalidOrderTotalException("Order total is required");
        }
        if (orderTotal.signum() < 0) {
            throw new InvalidOrderTotalException("Order total must not be negative");
        }
    }

    private void validateZone(DistanceZone zone) {
        if (zone == null) {
            throw new InvalidZoneException("Zone is required");
        }
    }

    private void validateWeight(BigDecimal weightKg) {
        if (weightKg == null) {
            throw new InvalidWeightException("Weight is required");
        }
        if (weightKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidWeightException("Weight must be greater than 0kg");
        }
        if (weightKg.compareTo(MAX_WEIGHT_KG) > 0) {
            throw new InvalidWeightException("Weight must be no more than 50kg");
        }
    }
}

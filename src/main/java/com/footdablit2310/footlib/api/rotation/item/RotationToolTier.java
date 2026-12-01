package com.footdablit2310.footlib.api.rotation.item;

import java.util.Map;

public record RotationToolTier(
        double precisionDegrees,
        int durability
) {
    public static final Map<String, RotationToolTier> TIERS = Map.of(
            "copper", new RotationToolTier(22.5, 1024),
            "iron", new RotationToolTier(11.25, 2048),
            "gold", new RotationToolTier(5.0, 512),
            "amethyst", new RotationToolTier(2.5, 4096),
            "diamond", new RotationToolTier(1.0, 8192),
            "netherite", new RotationToolTier(0.1, 16384),
            "ultra_netherite", new RotationToolTier(1.0E-7, 32768)
    );

    public RotationToolTier {
        if (!Double.isFinite(precisionDegrees)
                || precisionDegrees <= 0.0
                || precisionDegrees >= 360.0) {
            throw new IllegalArgumentException(
                    "precisionDegrees must be in (0, 360)"
            );
        }

        if (durability <= 0) {
            throw new IllegalArgumentException("durability must be positive");
        }
    }

    public static RotationToolTier get(String name) {
        RotationToolTier tier = TIERS.get(name);

        if (tier == null) {
            throw new IllegalArgumentException("Unknown rotation tier: " + name);
        }

        return tier;
    }
}
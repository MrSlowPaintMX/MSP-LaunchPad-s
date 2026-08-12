package com.mrslowpaint.launchpads.api;

public record LaunchPadView(
        String name,
        String world,
        int x,
        int y,
        int z,
        double directionX,
        double directionZ,
        double horizontalPower,
        double verticalPower,
        double cooldownSeconds,
        boolean preventFallDamage,
        boolean enabled
) {
}

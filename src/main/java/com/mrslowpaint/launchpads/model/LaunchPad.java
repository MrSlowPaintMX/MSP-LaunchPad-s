package com.mrslowpaint.launchpads.model;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.Objects;

public record LaunchPad(
        String name,
        String world,
        int x,
        int y,
        int z,
        double directionX,
        double directionZ,
        double horizontalPower,
        double verticalPower,
        long cooldownMillis,
        boolean preventFallDamage,
        boolean enabled
) {
    public LaunchPad {
        name = normalizeName(name);
        world = Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("world cannot be blank");
        }
        if (!Double.isFinite(horizontalPower) || horizontalPower < 0.0 || horizontalPower > 10.0) {
            throw new IllegalArgumentException("horizontalPower must be between 0 and 10");
        }
        if (!Double.isFinite(verticalPower) || verticalPower < 0.0 || verticalPower > 5.0) {
            throw new IllegalArgumentException("verticalPower must be between 0 and 5");
        }
        if (cooldownMillis < 0L || cooldownMillis > 300_000L) {
            throw new IllegalArgumentException("cooldownMillis must be between 0 and 300000");
        }

        Vector direction = normalizedDirection(directionX, directionZ);
        directionX = direction.getX();
        directionZ = direction.getZ();
        // Retained in the public model for compatibility with 1.0.0 integrations.
        // Fall damage protection is mandatory from 1.0.1 onward.
        preventFallDamage = true;
    }

    public static String normalizeName(String value) {
        String normalized = Objects.requireNonNull(value, "name").toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9_-]{1,32}")) {
            throw new IllegalArgumentException("invalid launch pad name");
        }
        return normalized;
    }

    public static Vector normalizedDirection(double x, double z) {
        Vector direction = new Vector(x, 0.0, z);
        if (!Double.isFinite(x) || !Double.isFinite(z) || direction.lengthSquared() < 0.0001) {
            return new Vector(0.0, 0.0, 1.0);
        }
        return direction.normalize();
    }

    public Vector velocity() {
        return new Vector(directionX * horizontalPower, verticalPower, directionZ * horizontalPower);
    }

    public String locationKey() {
        return locationKey(world, x, y, z);
    }

    public static String locationKey(Block block) {
        return locationKey(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }

    public static String locationKey(String world, int x, int y, int z) {
        return world.toLowerCase(Locale.ROOT) + ':' + x + ':' + y + ':' + z;
    }

    public Location center(World loadedWorld) {
        return new Location(loadedWorld, x + 0.5, y + 0.35, z + 0.5);
    }

    public LaunchPad withPower(double horizontal, double vertical) {
        return new LaunchPad(name, world, x, y, z, directionX, directionZ,
                horizontal, vertical, cooldownMillis, preventFallDamage, enabled);
    }

    public LaunchPad withDirection(double newX, double newZ) {
        return new LaunchPad(name, world, x, y, z, newX, newZ,
                horizontalPower, verticalPower, cooldownMillis, preventFallDamage, enabled);
    }

    public LaunchPad withCooldown(long newCooldownMillis) {
        return new LaunchPad(name, world, x, y, z, directionX, directionZ,
                horizontalPower, verticalPower, newCooldownMillis, preventFallDamage, enabled);
    }

    @Deprecated(forRemoval = false, since = "1.0.1")
    public LaunchPad withFallProtection(boolean value) {
        return new LaunchPad(name, world, x, y, z, directionX, directionZ,
                horizontalPower, verticalPower, cooldownMillis, value, enabled);
    }

    public LaunchPad withEnabled(boolean value) {
        return new LaunchPad(name, world, x, y, z, directionX, directionZ,
                horizontalPower, verticalPower, cooldownMillis, preventFallDamage, value);
    }
}

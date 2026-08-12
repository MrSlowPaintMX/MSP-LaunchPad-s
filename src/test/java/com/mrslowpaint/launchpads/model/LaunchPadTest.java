package com.mrslowpaint.launchpads.model;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LaunchPadTest {
    @Test
    void normalizesNameAndDirection() {
        LaunchPad pad = pad("SPAWN", 4.0, 3.0);

        assertEquals("spawn", pad.name());
        assertEquals(1.0, Math.hypot(pad.directionX(), pad.directionZ()), 0.00001);
    }

    @Test
    void calculatesVelocityFromDirectionAndPower() {
        LaunchPad pad = pad("spawn", 0.0, 2.0).withPower(2.5, 1.2);

        Vector velocity = pad.velocity();
        assertEquals(0.0, velocity.getX(), 0.00001);
        assertEquals(1.2, velocity.getY(), 0.00001);
        assertEquals(2.5, velocity.getZ(), 0.00001);
    }

    @Test
    void rejectsUnsafeNamesAndPower() {
        assertThrows(IllegalArgumentException.class, () -> pad("not a valid name", 0.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> pad("spawn", 0.0, 1.0).withPower(11.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> pad("spawn", 0.0, 1.0).withCooldown(301_000L));
    }

    @Test
    void immutableEditsKeepLocationAndOtherSettings() {
        LaunchPad original = pad("spawn", 1.0, 0.0);
        LaunchPad edited = original.withCooldown(4_000L).withFallProtection(false).withEnabled(false);

        assertEquals(original.locationKey(), edited.locationKey());
        assertEquals(4_000L, edited.cooldownMillis());
        assertTrue(edited.preventFallDamage());
        assertTrue(!edited.enabled());
    }

    @Test
    void fallProtectionCannotBeDisabled() {
        LaunchPad pad = new LaunchPad("spawn", "world", 10, 64, -5,
                0.0, 1.0, 2.2, 1.05, 2_500L, false, true);

        assertTrue(pad.preventFallDamage());
    }

    private static LaunchPad pad(String name, double directionX, double directionZ) {
        return new LaunchPad(name, "world", 10, 64, -5,
                directionX, directionZ, 2.2, 1.05, 2_500L, true, true);
    }
}

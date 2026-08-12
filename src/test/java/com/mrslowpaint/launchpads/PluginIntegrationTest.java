package com.mrslowpaint.launchpads;

import com.mrslowpaint.launchpads.api.MSPLaunchPadsAPI;
import com.mrslowpaint.launchpads.event.LaunchPadActivateEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginIntegrationTest {
    private ServerMock server;
    private MSPLaunchPadsPlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() throws Exception {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(MSPLaunchPadsPlugin.class);
        plugin.getConfig().set("effects.particles.enabled", false);
        plugin.getConfig().set("effects.sound.enabled", false);
        plugin.getConfig().set("effects.action-bar.enabled", false);
        plugin.reloadLaunchPads();

        player = server.addPlayer();
        player.setOp(true);
        player.teleport(new Location(player.getWorld(), 0.5, 65.0, 0.5, 0.0f, 0.0f));
        player.getWorld().getBlockAt(0, 64, 0).setType(Material.LIGHT_WEIGHTED_PRESSURE_PLATE);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void enablesAndRegistersItsPublicApi() {
        assertTrue(plugin.isEnabled());
        assertEquals("MSP-LaunchPads", plugin.getName());
        assertNotNull(plugin.getCommand("msplaunchpads"));
        assertNotNull(api());
    }

    @Test
    void commandCreatesAndPersistsAPad() {
        assertTrue(player.performCommand("launchpad create spawn"));

        assertTrue(api().launchPad("spawn").isPresent());
        assertEquals(1, api().launchPads().size());
        File padsFile = new File(plugin.getDataFolder(), "pads.yml");
        assertTrue(padsFile.isFile());
        assertTrue(padsFile.length() > 0L);
    }

    @Test
    void commandDetectsAThinPressurePlateAtThePlayersFeet() {
        player.teleport(new Location(player.getWorld(), 0.5, 64.0625, 0.5, 0.0f, 0.0f));

        assertTrue(player.performCommand("launchpad create thin_plate"));
        assertTrue(api().launchPad("thin_plate").isPresent());
        assertEquals(64, api().launchPad("thin_plate").orElseThrow().y());
    }

    @Test
    void apiLaunchesPlayerAndAppliesCooldown() {
        assertTrue(player.performCommand("launchpad create spawn"));

        assertTrue(api().launch(player, "spawn"));
        assertTrue(player.getVelocity().getY() > 0.0);
        assertFalse(api().launch(player, "spawn"));
    }

    @Test
    @SuppressWarnings("deprecation")
    void launchCancelsTheNextFallDamageEvent() {
        assertTrue(player.performCommand("launchpad create spawn"));
        assertTrue(api().launch(player, "spawn"));

        EntityDamageEvent landing = new EntityDamageEvent(
                player, EntityDamageEvent.DamageCause.FALL, 8.0);
        server.getPluginManager().callEvent(landing);

        assertTrue(landing.isCancelled());
        assertEquals(0.0f, player.getFallDistance());

        EntityDamageEvent laterFall = new EntityDamageEvent(
                player, EntityDamageEvent.DamageCause.FALL, 8.0);
        server.getPluginManager().callEvent(laterFall);
        assertFalse(laterFall.isCancelled());
    }

    @Test
    void steppingOntoRegisteredBlockTriggersTheLaunch() {
        assertTrue(player.performCommand("launchpad create spawn"));
        Location from = new Location(player.getWorld(), 1.5, 65.0, 0.5);
        Location to = player.getLocation().clone();

        server.getPluginManager().callEvent(new PlayerMoveEvent(player, from, to));

        assertTrue(player.getVelocity().getY() > 0.0);
    }

    @Test
    void activationCanBeCancelledByAnotherPlugin() {
        assertTrue(player.performCommand("launchpad create spawn"));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void cancelLaunch(LaunchPadActivateEvent event) {
                event.setCancelled(true);
            }
        }, plugin);

        assertFalse(api().launch(player, "spawn"));
    }

    private MSPLaunchPadsAPI api() {
        return server.getServicesManager().load(MSPLaunchPadsAPI.class);
    }
}

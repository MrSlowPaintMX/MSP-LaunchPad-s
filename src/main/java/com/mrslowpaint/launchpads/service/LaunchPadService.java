package com.mrslowpaint.launchpads.service;

import com.mrslowpaint.launchpads.api.LaunchPadView;
import com.mrslowpaint.launchpads.event.LaunchPadActivateEvent;
import com.mrslowpaint.launchpads.model.LaunchPad;
import com.mrslowpaint.launchpads.storage.LaunchPadRepository;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class LaunchPadService {
    private static final long LANDING_GRACE_MILLIS = 500L;

    private final JavaPlugin plugin;
    private final LaunchPadRepository repository;

    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Map<UUID, Long> fallProtection = new HashMap<>();

    private Set<Material> allowedMaterials = Set.of();
    private Set<GameMode> ignoredGameModes = Set.of(GameMode.SPECTATOR);
    private boolean requirePermission;
    private boolean protectPadBlocks;
    private boolean particlesEnabled;
    private Particle particle;
    private int particleCount;
    private double particleOffset;
    private double particleExtra;
    private boolean soundEnabled;
    private Sound sound;
    private float soundVolume;
    private float soundPitch;
    private boolean actionBarEnabled;
    private String actionBarMessage;

    public LaunchPadService(JavaPlugin plugin, LaunchPadRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
        reloadSettings();
    }

    public void reloadSettings() {
        FileConfiguration config = plugin.getConfig();
        requirePermission = config.getBoolean("launch.require-permission", true);
        protectPadBlocks = config.getBoolean("protection.protect-pad-blocks", true);
        Set<Material> materials = new HashSet<>();
        for (String value : config.getStringList("creation.allowed-materials")) {
            Material material = Material.matchMaterial(value);
            if (material == null) {
                plugin.getLogger().warning("Unknown material in creation.allowed-materials: " + value);
            } else {
                materials.add(material);
            }
        }
        allowedMaterials = Set.copyOf(materials);

        EnumSet<GameMode> gameModes = EnumSet.noneOf(GameMode.class);
        for (String value : config.getStringList("launch.ignored-game-modes")) {
            try {
                gameModes.add(GameMode.valueOf(value.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Unknown game mode in launch.ignored-game-modes: " + value);
            }
        }
        ignoredGameModes = Set.copyOf(gameModes);

        particlesEnabled = config.getBoolean("effects.particles.enabled", true);
        particle = parseParticle(config.getString("effects.particles.type", "CLOUD"));
        particleCount = Math.max(0, config.getInt("effects.particles.count", 20));
        particleOffset = Math.max(0.0, config.getDouble("effects.particles.offset", 0.35));
        particleExtra = Math.max(0.0, config.getDouble("effects.particles.extra", 0.03));

        soundEnabled = config.getBoolean("effects.sound.enabled", true);
        sound = parseSound(config.getString("effects.sound.type", "ENTITY_BREEZE_WIND_BURST"));
        soundVolume = (float) Math.max(0.0, config.getDouble("effects.sound.volume", 1.0));
        soundPitch = (float) Math.max(0.01, Math.min(2.0, config.getDouble("effects.sound.pitch", 1.1)));

        actionBarEnabled = config.getBoolean("effects.action-bar.enabled", true);
        actionBarMessage = MessageService.color(config.getString("effects.action-bar.message", "&b&lLAUNCH!"));
    }

    public boolean activate(Player player, LaunchPad pad) {
        return activate(player, pad, false, false);
    }

    public boolean activate(Player player, LaunchPad pad, boolean bypassPermission, boolean bypassCooldown) {
        if (!pad.enabled() || ignoredGameModes.contains(player.getGameMode())) {
            return false;
        }
        if (!bypassPermission && requirePermission && !player.hasPermission("msplaunchpads.use")) {
            return false;
        }

        long now = System.currentTimeMillis();
        if (!bypassCooldown && onCooldown(player.getUniqueId(), pad.name(), now)) {
            return false;
        }

        LaunchPadActivateEvent event = new LaunchPadActivateEvent(player, view(pad), pad.velocity());
        plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        Vector velocity = event.getVelocity();
        player.setFallDistance(0.0f);
        player.setVelocity(velocity);
        cooldowns.computeIfAbsent(player.getUniqueId(), ignored -> new HashMap<>())
                .put(pad.name(), now + pad.cooldownMillis());
        // Fall protection belongs to the launch itself, not to an individual pad setting.
        // Keeping the launch timestamp lets protection last for unusually long jumps while
        // avoiding an immediate cleanup while the player is still standing on the pad.
        fallProtection.put(player.getUniqueId(), now);
        playEffects(player, pad);
        return true;
    }

    public boolean consumeFallProtection(UUID playerId) {
        return fallProtection.remove(playerId) != null;
    }

    public void checkLanding(Player player) {
        UUID playerId = player.getUniqueId();
        Long launchedAt = fallProtection.get(playerId);
        if (launchedAt == null
                || System.currentTimeMillis() - launchedAt < LANDING_GRACE_MILLIS
                || !player.isOnGround()) {
            return;
        }

        // Damage is calculated as the player lands. Waiting one tick gives the FALL event
        // the first chance to consume protection; harmless landings are cleaned up here.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            Long activeLaunch = fallProtection.get(playerId);
            if (launchedAt.equals(activeLaunch) && player.isOnGround()) {
                fallProtection.remove(playerId);
            }
        });
    }

    public void forget(UUID playerId) {
        cooldowns.remove(playerId);
        fallProtection.remove(playerId);
    }

    public Block blockBeneath(Location location) {
        Block feetBlock = location.getBlock();
        if (isTriggerCandidate(feetBlock)) {
            return feetBlock;
        }

        // Thin blocks such as pressure plates may contain the player's feet instead
        // of being a full block below them. The fallback still supports full blocks.
        return location.clone().subtract(0.0, 0.2, 0.0).getBlock();
    }

    public boolean isAllowedMaterial(Material material) {
        return allowedMaterials.isEmpty() || allowedMaterials.contains(material);
    }

    public boolean protectPadBlocks() {
        return protectPadBlocks;
    }

    public Optional<LaunchPad> padAt(Block block) {
        return repository.findAt(block);
    }

    private boolean isTriggerCandidate(Block block) {
        return !block.getType().isAir()
                && (repository.findAt(block).isPresent() || isAllowedMaterial(block.getType()));
    }

    public LaunchPadView view(LaunchPad pad) {
        return new LaunchPadView(
                pad.name(), pad.world(), pad.x(), pad.y(), pad.z(),
                pad.directionX(), pad.directionZ(), pad.horizontalPower(), pad.verticalPower(),
                pad.cooldownMillis() / 1_000.0, pad.preventFallDamage(), pad.enabled()
        );
    }

    private boolean onCooldown(UUID playerId, String padName, long now) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) {
            return false;
        }
        Long expiresAt = playerCooldowns.get(padName);
        if (expiresAt == null) {
            return false;
        }
        if (expiresAt <= now) {
            playerCooldowns.remove(padName);
            if (playerCooldowns.isEmpty()) {
                cooldowns.remove(playerId);
            }
            return false;
        }
        return true;
    }

    @SuppressWarnings("deprecation")
    private void playEffects(Player player, LaunchPad pad) {
        Location center = pad.center(player.getWorld());
        if (particlesEnabled && particle != null && particleCount > 0) {
            player.getWorld().spawnParticle(particle, center, particleCount,
                    particleOffset, 0.1, particleOffset, particleExtra);
        }
        if (soundEnabled && sound != null) {
            player.getWorld().playSound(center, sound, soundVolume, soundPitch);
        }
        if (actionBarEnabled && !actionBarMessage.isBlank()) {
            try {
                // The bridge is retained so the same JAR supports current Paper and Spigot.
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        TextComponent.fromLegacyText(actionBarMessage));
            } catch (UnsupportedOperationException ignored) {
                // Some test harnesses do not implement the legacy Spigot action-bar bridge.
            }
        }
    }

    private Particle parseParticle(String value) {
        try {
            return Particle.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Unknown particle '" + value + "'; particle effects are disabled.");
            return null;
        }
    }

    @SuppressWarnings("removal")
    private Sound parseSound(String value) {
        Sound resolved = Registry.SOUNDS.match(value);
        if (resolved == null) {
            try {
                // Fallback for implementations whose runtime registry is populated after plugin construction.
                resolved = Sound.valueOf(value.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // The warning below explains the invalid configuration value.
            }
        }
        if (resolved == null) {
            plugin.getLogger().warning("Unknown sound '" + value + "'; sound effects are disabled.");
        }
        return resolved;
    }
}

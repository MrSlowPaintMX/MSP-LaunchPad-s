package com.mrslowpaint.launchpads.storage;

import com.mrslowpaint.launchpads.model.LaunchPad;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class LaunchPadRepository {
    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, LaunchPad> padsByName = new LinkedHashMap<>();
    private final Map<String, String> namesByLocation = new LinkedHashMap<>();

    public LaunchPadRepository(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "pads.yml");
    }

    public synchronized void load() throws IOException, InvalidConfigurationException {
        padsByName.clear();
        namesByLocation.clear();

        if (!file.exists()) {
            Files.createDirectories(file.toPath().getParent());
            save();
            return;
        }

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(file);
        ConfigurationSection root = yaml.getConfigurationSection("pads");
        if (root == null) {
            return;
        }

        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) {
                continue;
            }

            try {
                LaunchPad pad = readPad(key, section);
                if (padsByName.containsKey(pad.name()) || namesByLocation.containsKey(pad.locationKey())) {
                    plugin.getLogger().warning("Skipped duplicate launch pad '" + key + "' in pads.yml.");
                    continue;
                }
                padsByName.put(pad.name(), pad);
                namesByLocation.put(pad.locationKey(), pad.name());
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Skipped invalid launch pad '" + key + "': " + exception.getMessage());
            }
        }
    }

    public synchronized void save() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        for (LaunchPad pad : padsByName.values()) {
            String base = "pads." + pad.name();
            yaml.set(base + ".world", pad.world());
            yaml.set(base + ".x", pad.x());
            yaml.set(base + ".y", pad.y());
            yaml.set(base + ".z", pad.z());
            yaml.set(base + ".direction.x", pad.directionX());
            yaml.set(base + ".direction.z", pad.directionZ());
            yaml.set(base + ".horizontal-power", pad.horizontalPower());
            yaml.set(base + ".vertical-power", pad.verticalPower());
            yaml.set(base + ".cooldown-millis", pad.cooldownMillis());
            yaml.set(base + ".enabled", pad.enabled());
        }
        yaml.save(file);
    }

    public synchronized boolean add(LaunchPad pad) {
        if (padsByName.containsKey(pad.name()) || namesByLocation.containsKey(pad.locationKey())) {
            return false;
        }
        padsByName.put(pad.name(), pad);
        namesByLocation.put(pad.locationKey(), pad.name());
        return true;
    }

    public synchronized void update(LaunchPad pad) {
        LaunchPad previous = padsByName.get(pad.name());
        if (previous == null) {
            throw new IllegalArgumentException("launch pad does not exist: " + pad.name());
        }
        namesByLocation.remove(previous.locationKey());
        padsByName.put(pad.name(), pad);
        namesByLocation.put(pad.locationKey(), pad.name());
    }

    public synchronized Optional<LaunchPad> remove(String name) {
        LaunchPad removed = padsByName.remove(normalizedLookup(name));
        if (removed != null) {
            namesByLocation.remove(removed.locationKey());
        }
        return Optional.ofNullable(removed);
    }

    public synchronized Optional<LaunchPad> find(String name) {
        return Optional.ofNullable(padsByName.get(normalizedLookup(name)));
    }

    public synchronized Optional<LaunchPad> findAt(Block block) {
        String name = namesByLocation.get(LaunchPad.locationKey(block));
        return name == null ? Optional.empty() : Optional.ofNullable(padsByName.get(name));
    }

    public synchronized List<LaunchPad> all() {
        return List.copyOf(new ArrayList<>(padsByName.values()));
    }

    public File file() {
        return file;
    }

    private static LaunchPad readPad(String name, ConfigurationSection section) {
        String world = section.getString("world");
        if (world == null || world.isBlank()) {
            throw new IllegalArgumentException("world is missing");
        }
        return new LaunchPad(
                name,
                world,
                section.getInt("x"),
                section.getInt("y"),
                section.getInt("z"),
                section.getDouble("direction.x", 0.0),
                section.getDouble("direction.z", 1.0),
                section.getDouble("horizontal-power", 2.2),
                section.getDouble("vertical-power", 1.05),
                section.getLong("cooldown-millis", 2_500L),
                true,
                section.getBoolean("enabled", true)
        );
    }

    private static String normalizedLookup(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }
}

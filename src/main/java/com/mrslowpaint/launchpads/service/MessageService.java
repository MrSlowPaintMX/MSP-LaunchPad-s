package com.mrslowpaint.launchpads.service;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.List;

public final class MessageService {
    private final JavaPlugin plugin;
    private YamlConfiguration messages;

    public MessageService(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        String fileName = plugin.getConfig().getString("language-file", "messages.yml");
        messages = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), fileName));
    }

    public String text(String path, Object... replacements) {
        return color(replace(messages.getString(path, "&cMissing message: " + path), replacements));
    }

    public List<String> lines(String path, Object... replacements) {
        return messages.getStringList(path).stream()
                .map(line -> color(replace(line, replacements)))
                .toList();
    }

    public void send(CommandSender sender, String path, Object... replacements) {
        String prefix = color(messages.getString("prefix", ""));
        sender.sendMessage(prefix + text(path, replacements));
    }

    public void sendLines(CommandSender sender, String path, Object... replacements) {
        lines(path, replacements).forEach(sender::sendMessage);
    }

    @SuppressWarnings("deprecation")
    public static String color(String input) {
        // Legacy colors keep messages compatible with both Paper and Spigot installations.
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }

    private static String replace(String input, Object... replacements) {
        String result = input == null ? "" : input;
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            result = result.replace(String.valueOf(replacements[i]), String.valueOf(replacements[i + 1]));
        }
        return result;
    }
}

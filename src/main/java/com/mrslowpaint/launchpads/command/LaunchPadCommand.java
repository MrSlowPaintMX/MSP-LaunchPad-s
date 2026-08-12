package com.mrslowpaint.launchpads.command;

import com.mrslowpaint.launchpads.MSPLaunchPadsPlugin;
import com.mrslowpaint.launchpads.model.LaunchPad;
import com.mrslowpaint.launchpads.service.LaunchPadService;
import com.mrslowpaint.launchpads.service.MessageService;
import com.mrslowpaint.launchpads.storage.LaunchPadRepository;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class LaunchPadCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBCOMMANDS = List.of(
            "help", "create", "remove", "setpower", "setdirection", "setcooldown",
            "enable", "disable", "test", "info", "list", "reload"
    );

    private final MSPLaunchPadsPlugin plugin;
    private final LaunchPadRepository repository;
    private final LaunchPadService service;
    private final MessageService messages;

    public LaunchPadCommand(MSPLaunchPadsPlugin plugin, LaunchPadRepository repository,
                            LaunchPadService service, MessageService messages) {
        this.plugin = plugin;
        this.repository = repository;
        this.service = service;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            messages.sendLines(sender, "help");
            return true;
        }

        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "create" -> create(sender, args);
            case "remove", "delete" -> remove(sender, args);
            case "setpower" -> setPower(sender, args);
            case "setdirection" -> setDirection(sender, args);
            case "setcooldown" -> setCooldown(sender, args);
            case "enable" -> setEnabled(sender, args, true);
            case "disable" -> setEnabled(sender, args, false);
            case "test" -> test(sender, args);
            case "info" -> info(sender, args);
            case "list" -> list(sender);
            case "reload" -> reload(sender);
            default -> {
                messages.send(sender, "unknown-subcommand");
                yield true;
            }
        };
    }

    private boolean create(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "msplaunchpads.admin.create")) {
            return true;
        }
        Player player = player(sender);
        if (player == null || args.length < 2) {
            return true;
        }

        String name;
        try {
            name = LaunchPad.normalizeName(args[1]);
        } catch (IllegalArgumentException exception) {
            messages.send(sender, "invalid-name");
            return true;
        }

        Block block = service.blockBeneath(player.getLocation());
        if (!service.isAllowedMaterial(block.getType())) {
            messages.send(sender, "invalid-material");
            return true;
        }

        Vector direction = LaunchPad.normalizedDirection(
                player.getLocation().getDirection().getX(),
                player.getLocation().getDirection().getZ());
        LaunchPad pad = new LaunchPad(
                name,
                block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ(),
                direction.getX(), direction.getZ(),
                bounded(plugin.getConfig().getDouble("launch.default-horizontal-power", 2.2), 0.0, 10.0),
                bounded(plugin.getConfig().getDouble("launch.default-vertical-power", 1.05), 0.0, 5.0),
                Math.round(bounded(plugin.getConfig().getDouble("launch.default-cooldown-seconds", 2.5),
                        0.0, 300.0) * 1_000.0),
                true,
                true
        );

        if (!repository.add(pad)) {
            messages.send(sender, "pad-exists");
            return true;
        }
        if (!save()) {
            repository.remove(pad.name());
            messages.send(sender, "storage-error");
            return true;
        }
        messages.send(sender, "pad-created", "{name}", pad.name());
        return true;
    }

    private boolean remove(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "msplaunchpads.admin.remove") || !hasName(args, sender)) {
            return true;
        }
        Optional<LaunchPad> removed = repository.remove(args[1]);
        if (removed.isEmpty()) {
            missing(sender, args[1]);
            return true;
        }
        if (!save()) {
            repository.add(removed.get());
            messages.send(sender, "storage-error");
            return true;
        }
        messages.send(sender, "pad-removed", "{name}", removed.get().name());
        return true;
    }

    private boolean setPower(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "msplaunchpads.admin.edit")) {
            return true;
        }
        if (args.length < 4) {
            messages.sendLines(sender, "help");
            return true;
        }
        LaunchPad pad = requiredPad(sender, args[1]);
        if (pad == null) {
            return true;
        }
        Double horizontal = number(sender, args[2]);
        Double vertical = number(sender, args[3]);
        if (horizontal == null || vertical == null) {
            return true;
        }
        if (horizontal < 0.0 || horizontal > 10.0 || vertical < 0.0 || vertical > 5.0) {
            messages.send(sender, "invalid-power");
            return true;
        }
        LaunchPad replacement = pad.withPower(horizontal, vertical);
        if (update(sender, pad, replacement)) {
            messages.send(sender, "power-updated",
                    "{name}", pad.name(),
                    "{horizontal}", decimal(horizontal),
                    "{vertical}", decimal(vertical));
        }
        return true;
    }

    private boolean setDirection(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "msplaunchpads.admin.edit") || !hasName(args, sender)) {
            return true;
        }
        Player player = player(sender);
        if (player == null) {
            return true;
        }
        LaunchPad pad = requiredPad(sender, args[1]);
        if (pad == null) {
            return true;
        }
        Vector facing = LaunchPad.normalizedDirection(
                player.getLocation().getDirection().getX(),
                player.getLocation().getDirection().getZ());
        if (update(sender, pad, pad.withDirection(facing.getX(), facing.getZ()))) {
            messages.send(sender, "direction-updated", "{name}", pad.name());
        }
        return true;
    }

    private boolean setCooldown(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "msplaunchpads.admin.edit")) {
            return true;
        }
        if (args.length < 3) {
            messages.sendLines(sender, "help");
            return true;
        }
        LaunchPad pad = requiredPad(sender, args[1]);
        if (pad == null) {
            return true;
        }
        Double seconds = number(sender, args[2]);
        if (seconds == null) {
            return true;
        }
        if (seconds < 0.0 || seconds > 300.0) {
            messages.send(sender, "invalid-cooldown");
            return true;
        }
        LaunchPad replacement = pad.withCooldown(Math.round(seconds * 1_000.0));
        if (update(sender, pad, replacement)) {
            messages.send(sender, "cooldown-updated",
                    "{name}", pad.name(), "{seconds}", decimal(seconds));
        }
        return true;
    }

    private boolean setEnabled(CommandSender sender, String[] args, boolean value) {
        if (!hasPermission(sender, "msplaunchpads.admin.edit") || !hasName(args, sender)) {
            return true;
        }
        LaunchPad pad = requiredPad(sender, args[1]);
        if (pad == null) {
            return true;
        }
        if (update(sender, pad, pad.withEnabled(value))) {
            messages.send(sender, "enabled-updated",
                    "{name}", pad.name(), "{value}", value ? "enabled" : "disabled");
        }
        return true;
    }

    private boolean test(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "msplaunchpads.admin.test") || !hasName(args, sender)) {
            return true;
        }
        Player player = player(sender);
        if (player == null) {
            return true;
        }
        LaunchPad pad = requiredPad(sender, args[1]);
        if (pad != null && !service.activate(player, pad, true, true)) {
            messages.send(sender, "launch-cancelled");
        }
        return true;
    }

    private boolean info(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "msplaunchpads.admin.list") || !hasName(args, sender)) {
            return true;
        }
        LaunchPad pad = requiredPad(sender, args[1]);
        if (pad == null) {
            return true;
        }
        messages.sendLines(sender, "info",
                "{name}", pad.name(),
                "{world}", pad.world(),
                "{x}", pad.x(), "{y}", pad.y(), "{z}", pad.z(),
                "{xdir}", decimal(pad.directionX()), "{zdir}", decimal(pad.directionZ()),
                "{horizontal}", decimal(pad.horizontalPower()),
                "{vertical}", decimal(pad.verticalPower()),
                "{cooldown}", decimal(pad.cooldownMillis() / 1_000.0),
                "{fall}", "automatic",
                "{enabled}", pad.enabled());
        return true;
    }

    private boolean list(CommandSender sender) {
        if (!hasPermission(sender, "msplaunchpads.admin.list")) {
            return true;
        }
        List<LaunchPad> pads = repository.all();
        if (pads.isEmpty()) {
            messages.send(sender, "list-empty");
            return true;
        }
        String names = String.join("&8, &f", pads.stream().map(LaunchPad::name).toList());
        messages.send(sender, "list-header", "{count}", pads.size(), "{pads}", names);
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!hasPermission(sender, "msplaunchpads.admin.reload")) {
            return true;
        }
        try {
            plugin.reloadLaunchPads();
            messages.send(sender, "reloaded");
        } catch (Exception exception) {
            plugin.getLogger().severe("Could not reload MSP-LaunchPads: " + exception.getMessage());
            messages.send(sender, "storage-error");
        }
        return true;
    }

    private boolean update(CommandSender sender, LaunchPad previous, LaunchPad replacement) {
        repository.update(replacement);
        if (save()) {
            return true;
        }
        repository.update(previous);
        messages.send(sender, "storage-error");
        return false;
    }

    private boolean save() {
        try {
            repository.save();
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save " + repository.file().getName() + ": " + exception.getMessage());
            return false;
        }
    }

    private LaunchPad requiredPad(CommandSender sender, String name) {
        Optional<LaunchPad> pad = repository.find(name);
        if (pad.isEmpty()) {
            missing(sender, name);
            return null;
        }
        return pad.get();
    }

    private void missing(CommandSender sender, String name) {
        messages.send(sender, "pad-missing", "{name}", name);
    }

    private boolean hasPermission(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        messages.send(sender, "no-permission");
        return false;
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        messages.send(sender, "player-only");
        return null;
    }

    private boolean hasName(String[] args, CommandSender sender) {
        if (args.length >= 2) {
            return true;
        }
        messages.sendLines(sender, "help");
        return false;
    }

    private Double number(CommandSender sender, String value) {
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed)) {
                throw new NumberFormatException("not finite");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            messages.send(sender, "invalid-number");
            return null;
        }
    }

    private static double bounded(double value, double minimum, double maximum) {
        if (!Double.isFinite(value)) {
            return minimum;
        }
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replaceAll("\\.?0+$", "");
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        List<String> choices = new ArrayList<>();
        if (args.length == 1) {
            StringUtil.copyPartialMatches(args[0], SUBCOMMANDS, choices);
        } else if (args.length == 2 && needsPadName(args[0])) {
            StringUtil.copyPartialMatches(args[1], repository.all().stream().map(LaunchPad::name).toList(), choices);
        }
        choices.sort(String.CASE_INSENSITIVE_ORDER);
        return choices;
    }

    private static boolean needsPadName(String subcommand) {
        return !subcommand.equalsIgnoreCase("create")
                && !subcommand.equalsIgnoreCase("list")
                && !subcommand.equalsIgnoreCase("reload")
                && !subcommand.equalsIgnoreCase("help");
    }
}

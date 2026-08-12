package com.mrslowpaint.launchpads;

import com.mrslowpaint.launchpads.api.LaunchPadView;
import com.mrslowpaint.launchpads.api.MSPLaunchPadsAPI;
import com.mrslowpaint.launchpads.command.LaunchPadCommand;
import com.mrslowpaint.launchpads.listener.LaunchPadListener;
import com.mrslowpaint.launchpads.model.LaunchPad;
import com.mrslowpaint.launchpads.service.LaunchPadService;
import com.mrslowpaint.launchpads.service.MessageService;
import com.mrslowpaint.launchpads.storage.LaunchPadRepository;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class MSPLaunchPadsPlugin extends JavaPlugin {
    private MessageService messages;
    private LaunchPadRepository repository;
    private LaunchPadService service;
    private MSPLaunchPadsAPI api;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveBundled("messages.yml");

        messages = new MessageService(this);
        repository = new LaunchPadRepository(this);
        try {
            repository.load();
        } catch (IOException | InvalidConfigurationException exception) {
            getLogger().severe("Could not load pads.yml: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        service = new LaunchPadService(this, repository);
        getServer().getPluginManager().registerEvents(new LaunchPadListener(service, messages), this);

        PluginCommand command = Objects.requireNonNull(getCommand("msplaunchpads"),
                "msplaunchpads command is missing from plugin.yml");
        LaunchPadCommand handler = new LaunchPadCommand(this, repository, service, messages);
        command.setExecutor(handler);
        command.setTabCompleter(handler);

        api = createApi();
        getServer().getServicesManager().register(
                MSPLaunchPadsAPI.class, api, this, ServicePriority.Normal);

        getLogger().info("MSP-LaunchPads " + getPluginMeta().getVersion()
                + " enabled with " + repository.all().size() + " launch pad(s) — created by MrSlowPaint.");
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
        if (repository != null) {
            try {
                repository.save();
            } catch (IOException exception) {
                getLogger().severe("Could not save pads.yml while disabling: " + exception.getMessage());
            }
        }
        getLogger().info("MSP-LaunchPads disabled — created by MrSlowPaint.");
    }

    public void reloadLaunchPads() throws IOException, InvalidConfigurationException {
        reloadConfig();
        messages.reload();
        repository.load();
        service.reloadSettings();
    }

    public MSPLaunchPadsAPI api() {
        return api;
    }

    private MSPLaunchPadsAPI createApi() {
        return new MSPLaunchPadsAPI() {
            @Override
            public Optional<LaunchPadView> launchPad(String name) {
                return repository.find(name).map(service::view);
            }

            @Override
            public List<LaunchPadView> launchPads() {
                return repository.all().stream().map(service::view).toList();
            }

            @Override
            public boolean launch(Player player, String launchPadName) {
                Objects.requireNonNull(player, "player");
                Optional<LaunchPad> pad = repository.find(launchPadName);
                return pad.isPresent() && service.activate(player, pad.get());
            }
        };
    }

    private void saveBundled(String resourceName) {
        if (!new File(getDataFolder(), resourceName).exists()) {
            saveResource(resourceName, false);
        }
    }
}

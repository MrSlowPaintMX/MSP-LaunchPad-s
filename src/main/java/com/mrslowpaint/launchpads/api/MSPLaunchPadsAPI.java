package com.mrslowpaint.launchpads.api;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

public interface MSPLaunchPadsAPI {
    Optional<LaunchPadView> launchPad(String name);

    List<LaunchPadView> launchPads();

    boolean launch(Player player, String launchPadName);
}

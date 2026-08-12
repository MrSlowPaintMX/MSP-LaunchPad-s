package com.mrslowpaint.launchpads.listener;

import com.mrslowpaint.launchpads.model.LaunchPad;
import com.mrslowpaint.launchpads.service.LaunchPadService;
import com.mrslowpaint.launchpads.service.MessageService;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;

public final class LaunchPadListener implements Listener {
    private final LaunchPadService service;
    private final MessageService messages;

    public LaunchPadListener(LaunchPadService service, MessageService messages) {
        this.service = service;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }

        service.checkLanding(event.getPlayer());

        Block previous = service.blockBeneath(event.getFrom());
        Block current = service.blockBeneath(event.getTo());
        if (sameBlock(previous, current)) {
            return;
        }

        service.padAt(current).ifPresent(pad -> service.activate(event.getPlayer(), pad));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)) {
            return;
        }
        if (service.consumeFallProtection(player.getUniqueId())) {
            event.setCancelled(true);
            player.setFallDistance(0.0f);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPadBreak(BlockBreakEvent event) {
        if (!service.protectPadBlocks()) {
            return;
        }
        service.padAt(event.getBlock()).ifPresent(pad -> {
            event.setCancelled(true);
            messages.send(event.getPlayer(), "pad-protected", "{name}", pad.name());
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (service.protectPadBlocks() && containsPad(event.getBlocks())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (service.protectPadBlocks() && containsPad(event.getBlocks())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        protectFromExplosion(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        protectFromExplosion(event.blockList());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.forget(event.getPlayer().getUniqueId());
    }

    private void protectFromExplosion(List<Block> blocks) {
        if (service.protectPadBlocks()) {
            blocks.removeIf(block -> service.padAt(block).isPresent());
        }
    }

    private boolean containsPad(List<Block> blocks) {
        return blocks.stream().map(service::padAt).anyMatch(java.util.Optional::isPresent);
    }

    private static boolean sameBlock(Block first, Block second) {
        return first.getWorld().equals(second.getWorld())
                && first.getX() == second.getX()
                && first.getY() == second.getY()
                && first.getZ() == second.getZ();
    }
}

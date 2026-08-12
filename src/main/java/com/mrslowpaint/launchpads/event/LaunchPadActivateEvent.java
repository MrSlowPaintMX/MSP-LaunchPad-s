package com.mrslowpaint.launchpads.event;

import com.mrslowpaint.launchpads.api.LaunchPadView;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

public final class LaunchPadActivateEvent extends PlayerEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final LaunchPadView launchPad;
    private Vector velocity;
    private boolean cancelled;

    public LaunchPadActivateEvent(Player player, LaunchPadView launchPad, Vector velocity) {
        super(player);
        this.launchPad = launchPad;
        this.velocity = velocity.clone();
    }

    public LaunchPadView getLaunchPad() {
        return launchPad;
    }

    public Vector getVelocity() {
        return velocity.clone();
    }

    public void setVelocity(Vector velocity) {
        if (velocity == null
                || !Double.isFinite(velocity.getX())
                || !Double.isFinite(velocity.getY())
                || !Double.isFinite(velocity.getZ())) {
            throw new IllegalArgumentException("velocity must be finite");
        }
        this.velocity = velocity.clone();
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}

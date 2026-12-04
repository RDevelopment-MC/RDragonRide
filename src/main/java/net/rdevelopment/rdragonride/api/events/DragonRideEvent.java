package net.rdevelopment.rdragonride.api.events;

import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

public class DragonRideEvent extends PlayerEvent implements Cancellable {
    public static HandlerList handlers = new HandlerList();
    public boolean cancelled;
    public EnderDragon dragon;

    public DragonRideEvent(@NotNull Player player, @NotNull EnderDragon dragon) {
        super(player);
        this.dragon = dragon;
    }

    @NotNull
    public EnderDragon getDragon() {
        return dragon;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @NotNull
    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    @NotNull
    public static HandlerList getHandlerList() {
        return handlers;
    }
}

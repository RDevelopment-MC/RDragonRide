package net.rdevelopment.rdragonride.api.events;

import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player successfully mounts their summoned dragon
 * Cancelling this event will prevent the player from riding the dragon
 */

public class DragonRideEvent extends PlayerEvent implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private boolean cancelled = false;
    private final EnderDragon dragon;

    public DragonRideEvent(@NotNull Player player, @NotNull EnderDragon dragon) {
        super(player);
        this.dragon = dragon;
    }

    /**
     * @return The dragon the player is about to ride
     */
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

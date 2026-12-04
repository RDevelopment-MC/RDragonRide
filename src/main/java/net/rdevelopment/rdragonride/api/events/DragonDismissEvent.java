package net.rdevelopment.rdragonride.api.events;

import net.rdevelopment.rdragonride.api.DismissReason;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

public class DragonDismissEvent extends PlayerEvent {
    public static HandlerList handlers = new HandlerList();
    public EnderDragon dragon;
    public DismissReason reason;

    public DragonDismissEvent(@NotNull Player player, @NotNull EnderDragon dragon, @NotNull DismissReason reason) {
        super(player);
        this.dragon = dragon;
        this.reason = reason;
    }

    @NotNull
    public EnderDragon getDragon() {
        return dragon;
    }

    @NotNull
    public DismissReason getReason() {
        return reason;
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

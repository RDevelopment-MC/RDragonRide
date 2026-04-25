package net.rdevelopment.rdragonride.api.events;

import net.rdevelopment.rdragonride.api.DismissReason;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

public class DragonDismissEvent extends PlayerEvent {
    private static final HandlerList handlers = new HandlerList();
    private final EnderDragon dragon;
    private final DismissReason reason;
    public DragonDismissEvent(@NotNull Player player, @NotNull EnderDragon dragon, @NotNull DismissReason reason) {
        super(player);
        this.dragon = dragon;
        this.reason = reason;
    }
    /** @return The dragon that was dismissed. May already be invalid/dead by the time handlers run */
    @NotNull
    public EnderDragon getDragon() {
        return dragon;
    }

    /** @return Why the dragon was dismissed */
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

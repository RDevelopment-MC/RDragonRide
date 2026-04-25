package net.rdevelopment.rdragonride.api;

import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;


/**
 * Represents an active dragon that is being ridden by a player.
 */
public class DragonData {
    private final Player owner;
    private final EnderDragon dragon;
    private final long spawnTick;

    public DragonData(Player owner, EnderDragon dragon, long spawnTick) {
        this.owner = owner;
        this.dragon = dragon;
        this.spawnTick = spawnTick;
    }

    /** @return The player who owns and rides this dragon. */
    public Player getOwner() {
        return owner;
    }

    /** @return The EnderDragon entity. */
    public EnderDragon getDragon() {
        return dragon;
    }

    /** @return The server tick when this dragon was spawned. */
    public long getSpawnTick() {
        return spawnTick;
    }
}

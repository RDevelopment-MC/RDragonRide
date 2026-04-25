package net.rdevelopment.rdragonride.api;

import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Public API entry point for RDragonRide.
 * Obtain the instance via RDragonRideAPI#get().
 * See the project README for full usage examples.
 */

public interface RDragonRideAPI {

    /**
     * Returns the registered API instance
     * @throws IllegalStateException if RDragonRide is not enabled
     */
    @NotNull
    static RDragonRideAPI get() {
        RDragonRideAPI instance = RDragonRideAPIProvider.INSTANCE;
        if (instance == null)
            throw new IllegalStateException("RDragonRide is not loaded or not enabled.");
        return instance;
    }

    /**
     * Summons a rideable dragon for the player using default config
     * If the player already has an active dragon it is dismissed first
     * Fires net.rdevelopment.rdragonride.api.events.DragonRideEvent - cancel it to abort
     *
     * @param player the player to summon for
     * @return the spawned dragon, or null if the event was cancelled
     */
    @Nullable
    EnderDragon summonDragon(@NotNull Player player);

    /**
     * Summons a rideable dragon for the player with the given config
     *
     * @param player the player to summon for
     * @param config configuration for this dragon
     * @return the spawned dragon, or {@code null} if the event was cancelled
     */
    @Nullable
    EnderDragon summonDragon(@NotNull Player player, @NotNull DragonConfig config);

    /**
     * Dismisses the player's active dragon
     * Fires {@link net.rdevelopment.rdragonride.api.events.DragonDismissEvent}.
     *
     * @param player the owner
     * @param reason why the dragon is being dismissed
     * @return true if a dragon was active and has been removed
     */
    boolean dismissDragon(@NotNull Player player, @NotNull DismissReason reason);


    /** @return true if the player currently has an active dragon */
    boolean hasDragon(@NotNull Player player);

    /**
     * @return the active dragon for this player, if any
     */
    @NotNull
    Optional<EnderDragon> getDragon(@NotNull Player player);

    /**
     * @return the UUID of the owner of the given dragon, if it is a RideableDragon
     */
    @NotNull
    Optional<UUID> getOwner(@NotNull EnderDragon dragon);

    /**
     * @return an unmodifiable snapshot of all player UUIDs that currently have an active dragon
     */
    @NotNull
    Set<UUID> getActiveOwners();

    /**
     * @return the number of ticks remaining on the player's dragon timer or -1 if the player has no active dragon
     */
    long getRemainingTicks(@NotNull Player player);

    /**
     * @return the cooldown remaining in ticks before the player can summon again or 0 if the player is off cooldown
     */
    long getSummonCooldownTicks(@NotNull Player player);

    /**
     * Fires a dragon fireball from the player (or their dragon if mounted)
     * Respects the fireball cooldown configured for that player's dragon
     *
     * @param player the shooter
     * @return true if the fireball was launched, false if on cooldown or no config found
     */
    boolean fireFireball(@NotNull Player player);

    /**
     * @return the fireball cooldown remaining in ticks for this player, or 0 if ready
     */
    long getFireballCooldownTicks(@NotNull Player player);
}

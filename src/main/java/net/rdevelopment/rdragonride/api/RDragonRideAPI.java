package net.rdevelopment.rdragonride.api;

import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface RDragonRideAPI {
    @NotNull
    static RDragonRideAPI get() {
        RDragonRideAPI instance = RDragonRideAPIProvider.instance;
        if (instance == null)
            throw new IllegalStateException("RDragonRide is not loaded or not enabled.");
        return instance;
    }

    @Nullable
    EnderDragon summonDragon(@NotNull Player player);

    @Nullable
    EnderDragon summonDragon(@NotNull Player player, @NotNull DragonConfig config);

    boolean dismissDragon(@NotNull Player player, @NotNull DismissReason reason);

    boolean hasDragon(@NotNull Player player);

    @NotNull
    Optional<EnderDragon> getDragon(@NotNull Player player);

    @NotNull
    Optional<UUID> getOwner(@NotNull EnderDragon dragon);

    @NotNull
    Set<UUID> getActiveOwners();

    long getRemainingTicks(@NotNull Player player);

    long getSummonCooldownTicks(@NotNull Player player);

    boolean fireFireball(@NotNull Player player);

    long getFireballCooldownTicks(@NotNull Player player);
}

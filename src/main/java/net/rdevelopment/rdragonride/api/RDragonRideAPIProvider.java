package net.rdevelopment.rdragonride.api;

/**
 * Internal singleton holder.
 * External plugins must not use this class directly – use RDragonRideAPI#get().
 */
public final class RDragonRideAPIProvider {
    static RDragonRideAPI INSTANCE = null;

    private RDragonRideAPIProvider() {}

    public static void register(RDragonRideAPI api) {
        if (INSTANCE != null) throw new IllegalStateException("RDragonRideAPI has already been registered.");
        INSTANCE = api;
    }
    public static void unregister() {
        INSTANCE = null;
    }
}

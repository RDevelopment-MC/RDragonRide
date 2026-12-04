package net.rdevelopment.rdragonride.api;

public class RDragonRideAPIProvider {
    public static RDragonRideAPI instance;

    public static void register(RDragonRideAPI api) {
        if (instance != null) throw new IllegalStateException("RDragonRideAPI has already been registered.");
        instance = api;
    }

    public static void unregister() {
        instance = null;
    }
}

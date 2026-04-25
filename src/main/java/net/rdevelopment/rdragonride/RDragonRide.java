package net.rdevelopment.rdragonride;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.rdevelopment.rdragonride.api.DismissReason;
import net.rdevelopment.rdragonride.api.RDragonRideAPIProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class RDragonRide extends JavaPlugin {

    private DragonController dragonController;
    public static final MiniMessage mm = MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        dragonController = new DragonController(this);
        getServer().getPluginManager().registerEvents(dragonController, this);
        RDragonRideAPIProvider.register(dragonController);
        // Plugin startup logic
    }

    @Override
    public void onDisable() {
        if (dragonController != null) {
            dragonController.getActiveOwners().forEach(uuid -> {
                var player = getServer().getPlayer(uuid);
                if (player != null) dragonController.dismissDragon(player, DismissReason.API);
            });
        }
        RDragonRideAPIProvider.unregister();
        // Plugin shutdown logic
    }

    public DragonController getController() {
        return dragonController;
    }
}

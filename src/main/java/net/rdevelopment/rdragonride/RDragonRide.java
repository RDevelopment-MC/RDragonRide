package net.rdevelopment.rdragonride;

import net.rdevelopment.rdragonride.api.DismissReason;
import net.rdevelopment.rdragonride.api.RDragonRideAPIProvider;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class RDragonRide extends JavaPlugin {
    public DragonController dragonController;

    @Override
    public void onEnable() {
        dragonController = new DragonController(this);
        getServer().getPluginManager().registerEvents(dragonController, this);
        RDragonRideAPIProvider.register(dragonController);
    }

    @Override
    public void onDisable() {
        if (dragonController != null) {
            dragonController.getActiveOwners().forEach(uuid -> {
                Player player = getServer().getPlayer(uuid);
                if (player != null) dragonController.dismissDragon(player, DismissReason.API);
            });
        }
        RDragonRideAPIProvider.unregister();
    }

    public DragonController getDragonController() {
        return dragonController;
    }
}

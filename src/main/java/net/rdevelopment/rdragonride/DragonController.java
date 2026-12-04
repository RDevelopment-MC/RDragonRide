package net.rdevelopment.rdragonride;

import io.papermc.paper.entity.TeleportFlag;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.rdevelopment.rdragonride.api.DismissReason;
import net.rdevelopment.rdragonride.api.DragonConfig;
import net.rdevelopment.rdragonride.api.RDragonRideAPI;
import net.rdevelopment.rdragonride.api.events.DragonDismissEvent;
import net.rdevelopment.rdragonride.api.events.DragonRideEvent;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.DragonFireball;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class DragonController implements Listener, RDragonRideAPI {
    public RDragonRide plugin;
    public NamespacedKey keyDragon;
    public NamespacedKey keyOwner;
    public NamespacedKey keyFireball;
    public TeleportFlag[] teleportFlags;
    public MiniMessage miniMessage = MiniMessage.miniMessage();
    public long summonCooldownTicks = 12_000L;

    public Map<UUID, EnderDragon> activeDragons = new HashMap<>();
    public Map<UUID, DragonConfig> activeConfigs = new HashMap<>();
    public Map<UUID, Long> dragonSpawnTick = new HashMap<>();
    public Map<UUID, Long> summonCooldown = new HashMap<>();
    public Map<UUID, Long> fireballCooldown = new HashMap<>();
    public Map<UUID, BossBar> bossBars = new HashMap<>();
    public Set<UUID> controlledDismount = new HashSet<>();
    public Map<UUID, float[]> lastMovement = new HashMap<>();
    public Map<UUID, boolean[]> lastButtons = new HashMap<>();

    public DragonController(RDragonRide plugin) {
        this.plugin = plugin;
        this.keyDragon = new NamespacedKey(plugin, "rdragonride_dragon");
        this.keyOwner = new NamespacedKey(plugin, "rdragonride_owner");
        this.keyFireball = new NamespacedKey(plugin, "rdragon_fireball");
        try {
            Object flag = Class.forName("io.papermc.paper.entity.TeleportFlag$EntityState").getField("RETAIN_PASSENGERS").get(null);
            this.teleportFlags = new TeleportFlag[]{(TeleportFlag) flag};
        } catch (ReflectiveOperationException exception) {
            this.teleportFlags = new TeleportFlag[0];
        }
    }

    @Override
    public EnderDragon summonDragon(@NotNull Player player) {
        return summonDragon(player, DragonConfig.defaults());
    }

    @Override
    public EnderDragon summonDragon(@NotNull Player player, @NotNull DragonConfig config) {
        UUID uuid = player.getUniqueId();

        if (activeDragons.containsKey(uuid)) dismissDragon(player, DismissReason.API);

        long now = Bukkit.getCurrentTick();
        if (summonCooldown.containsKey(uuid)) {
            long remaining = (summonCooldown.get(uuid) + summonCooldownTicks) - now;
            if (remaining > 0) return null;
        }

        Location spawnLocation = player.getLocation().clone().add(0, 3, 0);
        EnderDragon dragon = player.getWorld().spawn(spawnLocation, EnderDragon.class, d -> {
            AttributeInstance maxHp = d.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(config.getMaxHealth());
                d.setHealth(maxHp.getValue());
            }
            d.setPersistent(false);
            d.setAI(true);
            d.setGravity(true);
            d.setInvulnerable(false);
            PersistentDataContainer pdc = d.getPersistentDataContainer();
            pdc.set(keyDragon, PersistentDataType.BOOLEAN, true);
            pdc.set(keyOwner,  PersistentDataType.STRING, uuid.toString());
        });

        DragonRideEvent event = new DragonRideEvent(player, dragon);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            dragon.remove();
            return null;
        }

        activeDragons.put(uuid, dragon);
        activeConfigs.put(uuid, config);
        dragonSpawnTick.put(uuid, now);
        summonCooldown.put(uuid, now);
        lastMovement.put(uuid, new float[]{0f, 0f});
        lastButtons.put(uuid, new boolean[]{false, false});

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (dragon.isValid()) dragon.addPassenger(player);
        }, 2L);

        if (config.isShowBossBar()) {
            BossBar bar = BossBar.bossBar(createBossBarTitle(player, config, config.getDurationTicks()), 1f, BossBar.Color.PURPLE, BossBar.Overlay.NOTCHED_10);
            player.showBossBar(bar);
            bossBars.put(uuid, bar);
        }

        player.getWorld().playSound(spawnLocation, Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1f);
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (activeDragons.get(uuid) != dragon) {
                task.cancel();
                return;
            }

            if (!dragon.isValid() || dragon.isDead()) {
                cleanupFull(player, uuid, DismissReason.DRAGON_DIED);
                task.cancel();
                return;
            }
            if (!player.isOnline()) {
                cleanupFull(player, uuid, DismissReason.OWNER_OFFLINE);
                dragon.remove();
                task.cancel();
                return;
            }

            long remaining = config.isPermanent() ? Long.MAX_VALUE : config.getDurationTicks() - (Bukkit.getCurrentTick() - now);
            if (remaining <= 0) {
                dismissDragon(player, DismissReason.TIMER_EXPIRED);
                task.cancel();
                return;
            }

            BossBar bar = bossBars.get(uuid);
            if (bar != null) {
                AttributeInstance maxHp = dragon.getAttribute(Attribute.MAX_HEALTH);
                double maxHealth = maxHp != null ? maxHp.getValue() : config.getMaxHealth();
                bar.progress((float) Math.clamp(dragon.getHealth() / maxHealth, 0.0, 1.0));
                if (!config.isPermanent() && remaining % 20 == 0) bar.name(createBossBarTitle(player, config, remaining));
                bar.color(remaining <= 100 ? BossBar.Color.RED : remaining <= 600 ? BossBar.Color.YELLOW : BossBar.Color.PURPLE);
            }

            if (remaining <= 100 && remaining % 20 == 0) player.sendActionBar(miniMessage.deserialize("<dark_purple><bold>RDragonRide</bold> <dark_gray>» <red>A sárkány eltűnik: <white>" + remaining / 20 + " mp"));

            float[] mov = lastMovement.getOrDefault(uuid, new float[]{0f, 0f});
            boolean[] btns = lastButtons.getOrDefault(uuid, new boolean[]{false, false});
            float forward = mov[0];
            float strafe = mov[1];
            boolean jumping = btns[0];
            boolean shifting = btns[1];

            float yaw = player.getLocation().getYaw();
            double radYaw = Math.toRadians(yaw);
            double radPitch = Math.toRadians(player.getLocation().getPitch());

            double dx = (-Math.sin(radYaw) * forward + Math.cos(radYaw) * strafe) * config.getBaseSpeed() * (strafe != 0 ? config.getStrafeFactor() : 1.0);
            double dz = (Math.cos(radYaw) * forward + Math.sin(radYaw) * strafe) * config.getBaseSpeed() * (strafe != 0 ? config.getStrafeFactor() : 1.0);
            double dy = 0;

            if (jumping) dy += config.getBaseSpeed() * config.getVerticalFactor();
            if (shifting) dy -= config.getBaseSpeed() * config.getVerticalFactor();
            if (forward > 0 && !jumping && !shifting) dy -= Math.sin(radPitch) * config.getBaseSpeed() * config.getPitchFactor();

            Location newLoc = dragon.getLocation().clone().add(dx, dy, dz);
            newLoc.setYaw(yaw + 180f);
            dragon.teleport(newLoc, teleportFlags);

            if (!dragon.getPassengers().contains(player)) {
                controlledDismount.add(uuid);
                dragon.addPassenger(player);
                controlledDismount.remove(uuid);
            }
        }, 0L, 1L);
        return dragon;
    }

    @Override
    public boolean dismissDragon(@NotNull Player player, @NotNull DismissReason reason) {
        UUID uuid = player.getUniqueId();
        EnderDragon dragon = activeDragons.remove(uuid);
        if (dragon == null) return false;
        Bukkit.getPluginManager().callEvent(new DragonDismissEvent(player, dragon, reason));
        cleanupState(uuid);
        if (dragon.isValid()) {
            controlledDismount.add(uuid);
            dragon.eject();
            controlledDismount.remove(uuid);
            dragon.remove();
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_DEATH, 0.5f, 1.5f);
        }
        return true;
    }

    @Override
    public boolean hasDragon(@NotNull Player player) {
        return activeDragons.containsKey(player.getUniqueId());
    }

    @Override
    public @NotNull Optional<EnderDragon> getDragon(@NotNull Player player) {
        return Optional.ofNullable(activeDragons.get(player.getUniqueId()));
    }

    @Override
    public @NotNull Optional<UUID> getOwner(@NotNull EnderDragon dragon) {
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (ownerStr == null) return Optional.empty();
        try {
            return Optional.of(UUID.fromString(ownerStr));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public @NotNull Set<UUID> getActiveOwners() {
        return Set.copyOf(activeDragons.keySet());
    }

    @Override
    public long getRemainingTicks(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        if (!activeDragons.containsKey(uuid)) return -1;
        DragonConfig cfg = activeConfigs.get(uuid);
        if (cfg.isPermanent()) return Long.MAX_VALUE;
        long elapsed = Bukkit.getCurrentTick() - dragonSpawnTick.getOrDefault(uuid, (long) Bukkit.getCurrentTick());
        return Math.max(0, cfg.getDurationTicks() - elapsed);
    }

    @Override
    public long getSummonCooldownTicks(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        if (!summonCooldown.containsKey(uuid)) return 0;
        return Math.max(0, (summonCooldown.get(uuid) + summonCooldownTicks) - Bukkit.getCurrentTick());
    }

    @Override
    public boolean fireFireball(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        DragonConfig cfg = activeConfigs.get(uuid);
        if (cfg == null || !cfg.isFireballEnabled()) return false;

        long now = Bukkit.getCurrentTick();
        if (fireballCooldown.containsKey(uuid)) {
            if ((fireballCooldown.get(uuid) + cfg.getFireballCooldownTicks()) - now > 0) return false;
        }
        fireballCooldown.put(uuid, now);

        Location eyeLoc = player.getEyeLocation();
        Vector dir = eyeLoc.getDirection().normalize();

        EnderDragon dragon = activeDragons.get(uuid);
        Location spawnLoc = (dragon != null && player.getVehicle() instanceof EnderDragon) ? dragon.getLocation().add(dir.clone().multiply(4.0)).add(0, 1, 0) : eyeLoc.clone().add(dir.clone().multiply(1.5));

        DragonFireball fireball = player.getWorld().spawn(spawnLoc, DragonFireball.class);
        fireball.setShooter(player);
        fireball.setDirection(dir.multiply(2.0));
        fireball.setIsIncendiary(true);
        fireball.setYield(3.0f);
        fireball.getPersistentDataContainer().set(keyFireball, PersistentDataType.STRING, uuid.toString());

        player.getWorld().playSound(spawnLoc, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 0.6f, 1.8f);
        return true;
    }

    @Override
    public long getFireballCooldownTicks(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        DragonConfig cfg = activeConfigs.get(uuid);
        if (cfg == null || !fireballCooldown.containsKey(uuid)) return 0;
        return Math.max(0, (fireballCooldown.get(uuid) + cfg.getFireballCooldownTicks()) - Bukkit.getCurrentTick());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerInput(PlayerInputEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (!activeDragons.containsKey(uuid)) return;
        Input in = event.getInput();
        lastMovement.put(uuid, new float[]{
                in.isForward() ? 1f : in.isBackward() ? -1f : 0f,
                in.isLeft() ? 1f : in.isRight() ? -1f : 0f
        });
        lastButtons.put(uuid, new boolean[]{in.isJump(), in.isSneak()});
    }

    @EventHandler
    public void onDismount(EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(event.getDismounted() instanceof EnderDragon)) return;
        UUID uuid = player.getUniqueId();
        if (!activeDragons.containsKey(uuid)) return;
        if (controlledDismount.contains(uuid)) return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onOwnerDamageDragon(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon)) return;
        if (!isRideableDragon(dragon)) return;
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (ownerStr == null) return;
        if (event.getDamager() instanceof Player p && p.getUniqueId().toString().equals(ownerStr)) {
            event.setCancelled(true);
            return;
        }
        if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player shooter && shooter.getUniqueId().toString().equals(ownerStr)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDragonDamageOwner(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof EnderDragon dragon)) return;
        if (!isRideableDragon(dragon)) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (victim.getUniqueId().toString().equals(ownerStr)) event.setCancelled(true);
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon && isRideableDragon(dragon)) {
            event.blockList().clear();
            return;
        }
        if (!(event.getEntity() instanceof DragonFireball fb)) return;
        if (!fb.getPersistentDataContainer().has(keyFireball, PersistentDataType.STRING)) return;
        event.blockList().clear();
    }

    @EventHandler
    public void onFireballHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof DragonFireball fb)) return;
        String ownerStr = fb.getPersistentDataContainer().get(keyFireball, PersistentDataType.STRING);
        if (ownerStr == null) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (victim.getUniqueId().toString().equals(ownerStr)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDragonDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon)) return;
        if (!isRideableDragon(dragon)) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (ownerStr == null) return;
        UUID ownerUuid = UUID.fromString(ownerStr);
        Player owner = Bukkit.getPlayer(ownerUuid);
        if (owner != null) {
            controlledDismount.add(ownerUuid);
            dragon.eject();
            controlledDismount.remove(ownerUuid);
            cleanupFull(owner, ownerUuid, DismissReason.DRAGON_DIED);
        } else {
            activeDragons.remove(ownerUuid);
            cleanupState(ownerUuid);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        UUID uuid = event.getEntity().getUniqueId();
        if (activeDragons.containsKey(uuid)) dismissDragon(event.getEntity(), DismissReason.OWNER_DIED);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (activeDragons.containsKey(uuid)) dismissDragon(event.getPlayer(), DismissReason.OWNER_OFFLINE);
    }

    public boolean isRideableDragon(EnderDragon dragon) {
        return dragon.getPersistentDataContainer().has(keyDragon, PersistentDataType.BOOLEAN);
    }

    public void cleanupState(UUID uuid) {
        activeConfigs.remove(uuid);
        dragonSpawnTick.remove(uuid);
        fireballCooldown.remove(uuid);
        lastMovement.remove(uuid);
        lastButtons.remove(uuid);
        BossBar bar = bossBars.remove(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (bar != null && player != null) player.hideBossBar(bar);
    }

    public void cleanupFull(Player player, UUID uuid, DismissReason reason) {
        EnderDragon dragon = activeDragons.get(uuid);
        if (dragon != null) Bukkit.getPluginManager().callEvent(new DragonDismissEvent(player, dragon, reason));
        activeDragons.remove(uuid);
        cleanupState(uuid);
    }

    public Component createBossBarTitle(Player player, DragonConfig config, long remainingTicks) {
        long seconds = remainingTicks / 20;
        String time = config.isPermanent() ? "∞" : seconds >= 60 ? seconds / 60 + " p " + seconds % 60 + " mp" : seconds + " mp";
        return miniMessage.deserialize("<dark_purple><bold><player> sárkánya</bold> <dark_gray>| <gray><time>", Placeholder.unparsed("player", player.getName()), Placeholder.unparsed("time", time));
    }
}

package net.rdevelopment.rdragonride;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import net.rdevelopment.rdragonride.api.DismissReason;
import net.rdevelopment.rdragonride.api.DragonConfig;
import net.rdevelopment.rdragonride.api.RDragonRideAPI;
import net.rdevelopment.rdragonride.api.events.DragonDismissEvent;
import net.rdevelopment.rdragonride.api.events.DragonRideEvent;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.DragonFireball;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.jspecify.annotations.NonNull;

import java.util.*;

import static net.rdevelopment.rdragonride.RDragonRide.mm;

/**
 * Core implementation – handles dragon spawning, control loop, and fireball shooting
 * Movement is replicated via ProtocolLib's ENTITY_TELEPORT packet; no NMS imports
 */
public class DragonController implements Listener, RDragonRideAPI {
    private final NamespacedKey keyDragon;
    private final NamespacedKey keyOwner;
    private final NamespacedKey keyFireball;

    private final Map<UUID, EnderDragon> activeDragons = new HashMap<>();
    private final Map<UUID, DragonConfig> activeConfigs = new HashMap<>();
    private final Map<UUID, Long> dragonSpawnTick = new HashMap<>();
    private final Map<UUID, Long> summonCooldown = new HashMap<>();
    private final Map<UUID, Long> fireballCooldown = new HashMap<>();
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
    private final Set<UUID> controlledDismount = new HashSet<>();
    private final Map<UUID, float[]> lastMovement = new HashMap<>();
    private final Map<UUID, boolean[]> lastButtons = new HashMap<>();

    private final RDragonRide plugin;
    @SuppressWarnings("unused")
    private final ProtocolManager protocol;

    private static final long SUMMON_COOLDOWN = 12_000L;

    public DragonController(RDragonRide plugin) {
        this.plugin = plugin;
        this.protocol = ProtocolLibrary.getProtocolManager();
        this.keyDragon = new NamespacedKey(plugin, "rdragonride_dragon");
        this.keyOwner = new NamespacedKey(plugin, "rdragonride_owner");
        this.keyFireball = new NamespacedKey(plugin, "rdragon_fireball");
    }

    @Override
    public EnderDragon summonDragon(@NonNull Player player) {
        return summonDragon(player, DragonConfig.defaults());
    }

    @Override
    public EnderDragon summonDragon(Player player, @NonNull DragonConfig config) {
        UUID uuid = player.getUniqueId();

        //If the player already has a dragon, dismiss it first
        if (activeDragons.containsKey(uuid)) dismissDragon(player, DismissReason.API);

        //Cooldown check
        long now = Bukkit.getCurrentTick();
        if (summonCooldown.containsKey(uuid)) {
            long remaining = (summonCooldown.get(uuid) + SUMMON_COOLDOWN) - now;
            if (remaining > 0) return null;
        }

        Location spawnLocation = player.getLocation().clone().add(0, 3, 0);
        EnderDragon dragon = player.getWorld().spawn(spawnLocation, EnderDragon.class, d -> {
            AttributeInstance maxHp = d.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) maxHp.setBaseValue(config.getMaxHealth());
            d.setHealth(config.getMaxHealth());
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
            String titleMM = config.isPermanent() ? "§5§l" + player.getName() + "'s Dragon" : "§5§l" + player.getName() + "'s Dragon §8| §7" + formatTime(config.getDurationTicks() / 20);

            BossBar bar = Bukkit.createBossBar(titleMM, BarColor.PURPLE, BarStyle.SEGMENTED_10);
            bar.setProgress(1.0);
            bar.addPlayer(player);
            bossBars.put(uuid, bar);
        }

        player.getWorld().playSound(spawnLocation, Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1f);
        startControlLoop(player, dragon, config);
        return dragon;
    }

    @Override
    public boolean dismissDragon(Player player, @NonNull DismissReason reason) {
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
    public boolean hasDragon(Player player) {
        return activeDragons.containsKey(player.getUniqueId());
    }

    @Override
    public @NonNull Optional<EnderDragon> getDragon(Player player) {
        return Optional.ofNullable(activeDragons.get(player.getUniqueId()));
    }

    @Override
    public @NonNull Optional<UUID> getOwner(EnderDragon dragon) {
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (ownerStr == null) return Optional.empty();
        try {
            return Optional.of(UUID.fromString(ownerStr));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public @NonNull Set<UUID> getActiveOwners() {
        return Set.copyOf(activeDragons.keySet());
    }

    @Override
    public long getRemainingTicks(Player player) {
        UUID uuid = player.getUniqueId();
        if (!activeDragons.containsKey(uuid)) return -1;
        DragonConfig cfg = activeConfigs.get(uuid);
        if (cfg.isPermanent()) return Long.MAX_VALUE;
        long elapsed = Bukkit.getCurrentTick() - dragonSpawnTick.getOrDefault(uuid, (long) Bukkit.getCurrentTick());
        return Math.max(0, cfg.getDurationTicks() - elapsed);
    }

    @Override
    public long getSummonCooldownTicks(Player player) {
        UUID uuid = player.getUniqueId();
        if (!summonCooldown.containsKey(uuid)) return 0;
        return Math.max(0, (summonCooldown.get(uuid) + SUMMON_COOLDOWN) - Bukkit.getCurrentTick());
    }

    @Override
    public boolean fireFireball(Player player) {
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
    public long getFireballCooldownTicks(Player player) {
        UUID uuid = player.getUniqueId();
        DragonConfig cfg = activeConfigs.get(uuid);
        if (cfg == null || !fireballCooldown.containsKey(uuid)) return 0;
        return Math.max(0, (fireballCooldown.get(uuid) + cfg.getFireballCooldownTicks()) - Bukkit.getCurrentTick());
    }

    private void startControlLoop(Player player, EnderDragon dragon, DragonConfig config) {
        UUID uuid = player.getUniqueId();
        long spawnTick = dragonSpawnTick.getOrDefault(uuid, (long) Bukkit.getCurrentTick());

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!activeDragons.containsKey(uuid)) {
                    cancel();
                    return;
                }

                if (!dragon.isValid() || dragon.isDead()) {
                    cleanupFull(player, uuid, DismissReason.DRAGON_DIED);
                    cancel();
                    return;
                }
                if (!player.isOnline()) {
                    cleanupFull(player, uuid, DismissReason.OWNER_OFFLINE);
                    dragon.remove();
                    cancel();
                    return;
                }

                //Timer (skipped for permanent dragons)
                if (!config.isPermanent()) {
                    long elapsed = Bukkit.getCurrentTick() - spawnTick;
                    long remaining = config.getDurationTicks() - elapsed;

                    if (remaining <= 0) {
                        dismissDragon(player, DismissReason.TIMER_EXPIRED);
                        cancel();
                        return;
                    }

                    updateBossBar(uuid, dragon, player, config, remaining);

                    //Countdown in actionbar
                    if (remaining <= 100 && remaining % 20 == 0) player.sendActionBar(mm.deserialize("<red><bold>✦</bold> Dragon disappears in: <white>" + (remaining / 20 + 1) + "s"));
                } else {
                    updateBossBarPermanent(uuid, dragon, player);
                }

                //Movement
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
                dragon.teleport(newLoc);

                if (!dragon.getPassengers().contains(player)) {
                    controlledDismount.add(uuid);
                    dragon.addPassenger(player);
                    controlledDismount.remove(uuid);
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void updateBossBar(UUID uuid, EnderDragon dragon, Player player, DragonConfig config, long remaining) {
        BossBar bar = bossBars.get(uuid);
        if (bar == null) return;

        AttributeInstance maxHp = dragon.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = maxHp != null ? maxHp.getValue() : config.getMaxHealth();
        bar.setProgress(Math.max(0.0, Math.min(1.0, dragon.getHealth() / maxHealth)));
        bar.setTitle("§5§l" + player.getName() + "'s Dragon §8| §7" + formatTime(remaining / 20));

        if (remaining <= 100) bar.setColor(BarColor.RED);
        else if (remaining <= 600) bar.setColor(BarColor.YELLOW);
        else bar.setColor(BarColor.PURPLE);
    }

    /** Update BossBar for permanent dragon */
    private void updateBossBarPermanent(UUID uuid, EnderDragon dragon, Player player) {
        BossBar bar = bossBars.get(uuid);
        if (bar == null) return;

        AttributeInstance maxHp = dragon.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = maxHp != null ? maxHp.getValue() : 500.0;
        bar.setProgress(Math.max(0.0, Math.min(1.0, dragon.getHealth() / maxHealth)));
        bar.setTitle("§5§l" + player.getName() + "'s Dragon §8| §7∞");
        bar.setColor(BarColor.PURPLE);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerInput(PlayerInputEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (!activeDragons.containsKey(uuid)) return;
        org.bukkit.Input in = event.getInput();
        lastMovement.put(uuid, new float[]{
                in.isForward() ? 1f : in.isBackward() ? -1f : 0f,
                in.isLeft() ? 1f : in.isRight() ? -1f : 0f
        });
        lastButtons.put(uuid, new boolean[]{in.isJump(), in.isSneak()});
    }

    @EventHandler
    public void onDismount(org.bukkit.event.entity.EntityDismountEvent event) {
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
        if (isOwnedDragon(dragon)) return;
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (ownerStr == null) return;
        if (event.getDamager() instanceof Player p && p.getUniqueId().toString().equals(ownerStr)) {
            event.setCancelled(true);
            return;
        }
        if (event.getDamager() instanceof org.bukkit.entity.Projectile proj && proj.getShooter() instanceof Player shooter && shooter.getUniqueId().toString().equals(ownerStr)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDragonDamageOwner(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof EnderDragon dragon)) return;
        if (isOwnedDragon(dragon)) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (victim.getUniqueId().toString().equals(ownerStr)) event.setCancelled(true);
    }

    @EventHandler
    public void onFireballExplode(EntityExplodeEvent event) {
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
        if (isOwnedDragon(dragon)) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
        String ownerStr = dragon.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (ownerStr == null) return;
        UUID ownerUuid = UUID.fromString(ownerStr);
        activeDragons.remove(ownerUuid);
        Player owner = Bukkit.getPlayer(ownerUuid);
        if (owner != null) {
            controlledDismount.add(ownerUuid);
            dragon.eject();
            controlledDismount.remove(ownerUuid);
            cleanupFull(owner, ownerUuid, DismissReason.DRAGON_DIED);
        } else {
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

    private boolean isOwnedDragon(EnderDragon dragon) {
        return !dragon.getPersistentDataContainer().has(keyDragon, PersistentDataType.BOOLEAN);
    }

    private void cleanupState(UUID uuid) {
        activeConfigs.remove(uuid);
        dragonSpawnTick.remove(uuid);
        fireballCooldown.remove(uuid);
        lastMovement.remove(uuid);
        lastButtons.remove(uuid);
        BossBar bar = bossBars.remove(uuid);
        if (bar != null) bar.removeAll();
    }

    private void cleanupFull(Player player, UUID uuid, DismissReason reason) {
        EnderDragon dragon = activeDragons.get(uuid);
        if (dragon != null) Bukkit.getPluginManager().callEvent(new DragonDismissEvent(player, dragon, reason));
        activeDragons.remove(uuid);
        cleanupState(uuid);
    }

    private String formatTime(long seconds) {
        return seconds >= 60 ? (seconds / 60) + "m " + (seconds % 60) + "s" : seconds + "s";
    }
}
<div align="center">

# RDragonRide

**Ride the Ender Dragon. No NMS. No compromises.**

[![Paper](https://img.shields.io/badge/Paper-1.21.4+-orange?style=for-the-badge)](https://papermc.io)
[![Java](https://img.shields.io/badge/Java-21+-blue?style=for-the-badge)](https://adoptium.net)

*Fully controllable Ender Dragon mount with a clean public API. No NMS, one jar for Paper 1.21.4 and newer.*

**[Documentation / Wiki](https://rdevelopment.roland882.dev/wiki/rdragonride.php)**

</div>

---

## Versions

| RDragonRide |  Paper  | Java |
|:-----------:|:-------:|:----:|
|    `1.0`    | 1.21.4+ | 21+  |

> Building from source requires JDK 25. The jar itself targets Java 21.

---

## Quick start

RDragonRide is a **developer API** — it does not add any in-game commands or items by itself. You integrate it into your own plugin to summon and control dragons.

**Server setup**
1. Drop the RDragonRide jar into `plugins/`
2. Restart the server

**Plugin integration**
1. Add RDragonRide as a dependency (see [API - integration guide](#api--integration-guide))
2. Call `RDragonRideAPI.get().summonDragon(player)` wherever you need it

---

## Project structure

```
net.rdevelopment.rdragonride
├── RDragonRide.java                  ← JavaPlugin entry point
├── DragonController.java             ← Core logic, Listener, API impl
└── api/
    ├── RDragonRideAPI.java           ← Public interface  ← start here
    ├── RDragonRideAPIProvider.java   ← Internal singleton holder
    ├── DragonConfig.java             ← Config object
    ├── Builder.java                  ← DragonConfig builder
    ├── DismissReason.java            ← Why a dragon was dismissed
    └── events/
        ├── DragonRideEvent.java      ← Fired when player mounts (cancellable)
        └── DragonDismissEvent.java   ← Fired when dragon is dismissed/despawned
```

---

## How movement works

The control loop ticks every server tick (20×/s):

1. **Input snapshot** — reads the latest `PlayerInputEvent` (forward / back / left / right / jump / sneak)
2. **Delta calculation** — computes `dx/dy/dz` from the player's yaw, pitch and the `DragonConfig` speed multipliers
3. **Server move** — teleports the dragon with its rider through the Paper API (zero NMS); the server syncs it to clients

The rider stays mounted via `dragon.addPassenger(player)`. Any accidental dismount is silently blocked with `EntityDismountEvent`.

---

## API — integration guide

### 1. Add the dependency

RDragonRide is not published to a Maven repository. Build the jar from source, then reference it locally:

```bash
git clone https://github.com/RDevelopment-MC/RDragonRide.git
cd RDragonRide
gradle build
```

The output is `build/libs/RDragonRide-1.0-all.jar`. Use it as a compile-only dependency; do **not** shade it into your plugin.

**Gradle (Groovy)**: copy the jar into your project's `libs/` folder
```groovy
dependencies {
    compileOnly files('libs/RDragonRide-1.0-all.jar')
}
```

**Gradle (Kotlin DSL)**
```kotlin
dependencies {
    compileOnly(files("libs/RDragonRide-1.0-all.jar"))
}
```

**Maven**: install the jar into your local repository first
```bash
mvn install:install-file -Dfile=RDragonRide-1.0-all.jar -DgroupId=net.rdevelopment -DartifactId=rdragonride -Dversion=1.0 -Dpackaging=jar
```
```xml
<dependency>
    <groupId>net.rdevelopment</groupId>
    <artifactId>rdragonride</artifactId>
    <version>1.0</version>
    <scope>provided</scope>
</dependency>
```

### 2. Declare the soft/hard dependency

```yaml
# plugin.yml
depend:
  - RDragonRide

# or optional:
softdepend:
  - RDragonRide
```

### 3. Get the API instance

```java
RDragonRideAPI api = RDragonRideAPI.get();
```

> `get()` throws `IllegalStateException` if RDragonRide is not loaded.  
> Use `softdepend` + a null-check if the integration should be optional.

---

### 4. Summon a dragon

```java
// Default config — 500 HP, 2 min timer, fireball enabled
api.summonDragon(player);

// Custom timed config
api.summonDragon(player, DragonConfig.builder()
        .durationTicks(6000) // 5 minutes
        .maxHealth(1000)
        .baseSpeed(1.1)
        .fireballEnabled(false)
        .showBossBar(true)
        .build());

// Permanent dragon — never times out
api.summonDragon(player, DragonConfig.permanent());

// Permanent with custom stats
api.summonDragon(player, DragonConfig.builder()
        .maxHealth(1000)
        .baseSpeed(1.2)
        .permanent(true)
        .build());
```

> Returns `null` if the player is on cooldown or a `DragonRideEvent` listener cancelled the summon.  
> The summon cooldown is 12000 ticks (10 minutes).  
> If the player already has an active dragon it is dismissed first, even if the new summon is then rejected.

---

### 5. Dismiss a dragon

```java
api.dismissDragon(player, DismissReason.MANUAL);
```

> Always fires `DragonDismissEvent`.  
> Returns `false` if the player had no active dragon.

---

### 6. Query state

```java
boolean active = api.hasDragon(player);
Optional<EnderDragon> mount = api.getDragon(player);
Optional<UUID> owner = api.getOwner(someDragonEntity);
Set<UUID> allOwners = api.getActiveOwners();

long ticksLeft = api.getRemainingTicks(player); // -1 = no dragon, Long.MAX_VALUE = permanent
long summonCD = api.getSummonCooldownTicks(player); // 0 = ready
```

> `getRemainingTicks()` returns `Long.MAX_VALUE` for permanent dragons — use `DragonConfig#isPermanent()` to distinguish.

---

### 7. Fire a fireball

```java
boolean fired = api.fireFireball(player);
if (!fired) {
    long cd = api.getFireballCooldownTicks(player);
    player.sendMessage("Cooldown: " + (cd / 20) + "s");
}
```

> Only works if `DragonConfig#isFireballEnabled()` is `true` for that player's dragon.

---

### 8. Listen to events

```java
@EventHandler
public void onMount(DragonRideEvent event) {
    // cancel to prevent mounting
    if (someCondition) event.setCancelled(true);
}

@EventHandler
public void onDismiss(DragonDismissEvent event) {
    switch (event.getReason()) {
        case TIMER_EXPIRED -> event.getPlayer().sendMessage("Time's up!");
        case DRAGON_DIED -> event.getPlayer().sendMessage("Your dragon was slain.");
        default -> {}
    }
}
```

---

## DragonConfig reference

| Option                  | Type      | Default | Description                                                                      |
|-------------------------|-----------|---------|----------------------------------------------------------------------------------|
| `durationTicks`         | `long`    | `2400`  | Ticks until auto-despawn *(20 ticks = 1 s)* — ignored when `permanent` is `true` |
| `maxHealth`             | `double`  | `500.0` | Dragon max HP (capped by the server, 1024 by default)                                                                    |
| `baseSpeed`             | `double`  | `0.9`   | Forward / back movement speed                                                    |
| `strafeFactor`          | `double`  | `0.65`  | Lateral speed relative to base                                                   |
| `verticalFactor`        | `double`  | `0.55`  | Jump / sneak vertical speed                                                      |
| `pitchFactor`           | `double`  | `0.45`  | Nose-down contribution when flying forward                                       |
| `showBossBar`           | `boolean` | `true`  | HP + timer boss bar shown to rider                                               |
| `fireballEnabled`       | `boolean` | `true`  | Allow rider to shoot dragon fireballs                                            |
| `fireballCooldownTicks` | `long`    | `600`   | Ticks between fireball shots *(600 = 30 s)*                                      |
| `permanent`             | `boolean` | `false` | Dragon never expires — only dismissed by death, disconnect, or explicit API call |

### Factory shorthands

```java
DragonConfig.defaults() // timed, all defaults
DragonConfig.permanent() // permanent, all other defaults
```

---

## DismissReason values

| Value           | When                                                      |
|-----------------|-----------------------------------------------------------|
| `MANUAL`        | Owner dismissed it intentionally                          |
| `TIMER_EXPIRED` | Duration ran out *(never fired for permanent dragons)*    |
| `DRAGON_DIED`   | Dragon took fatal damage                                  |
| `OWNER_DIED`    | Owner player died                                         |
| `OWNER_OFFLINE` | Owner disconnected                                        |
| `API`           | `dismissDragon(..., DismissReason.API)` called externally |

---

## Integration example

```java
public class DragonSword implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final DragonConfig CONFIG = DragonConfig.builder()
            .durationTicks(2400L)
            .maxHealth(500.0)
            .fireballEnabled(true)
            .fireballCooldownTicks(600L)
            .build();

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        event.setCancelled(true);

        RDragonRideAPI api = RDragonRideAPI.get();

        if (player.isSneaking()) {
            if (api.hasDragon(player)) {
                api.dismissDragon(player, DismissReason.MANUAL);
            } else {
                long cd = api.getSummonCooldownTicks(player);
                if (cd > 0) {
                    player.sendActionBar(MM.deserialize("<dark_purple>Cooldown: <light_purple>" + (cd / 20 + 1) + "s"));
                    return;
                }
                api.summonDragon(player, CONFIG);
            }
        } else {
            boolean fired = api.fireFireball(player);
            if (!fired) {
                long cd = api.getFireballCooldownTicks(player);
                player.sendActionBar(MM.deserialize("<red>Fireball cooldown: " + (cd / 20 + 1) + "s"));
            }
        }
    }

    @EventHandler
    public void onDismiss(DragonDismissEvent event) {
        switch (event.getReason()) {
            case TIMER_EXPIRED -> event.getPlayer().sendActionBar(MM.deserialize("<red><bold>✦</bold> Your dragon despawned."));
            case DRAGON_DIED -> event.getPlayer().sendActionBar(MM.deserialize("<red><bold>✦</bold> Your dragon died!"));
            default -> {}
        }
    }
}
```

---

<div style="text-align: center;">

Made by **Roland882** · Pull requests welcome

</div>
package net.rdevelopment.rdragonride.api;

/**
 * Immutable configuration for a summoned dragon
 * Use DragonConfig#builder() or DragonConfig#defaults() to create instances
 */

public final class DragonConfig {
    private final long durationTicks;
    private final double maxHealth;
    private final double baseSpeed;
    private final double strafeFactor;
    private final double verticalFactor;
    private final double pitchFactor;
    private final boolean showBossBar;
    private final boolean fireballEnabled;
    private final long fireballCooldownTicks;
    private final boolean permanent;
    DragonConfig(Builder builder) {
        this.durationTicks = builder.durationTicks;
        this.maxHealth = builder.maxHealth;
        this.baseSpeed = builder.baseSpeed;
        this.strafeFactor = builder.strafeFactor;
        this.verticalFactor = builder.verticalFactor;
        this.pitchFactor = builder.pitchFactor;
        this.showBossBar = builder.showBossBar;
        this.fireballEnabled = builder.fireballEnabled;
        this.fireballCooldownTicks = builder.fireballCooldownTicks;
        this.permanent = builder.permanent;
    }

    /** How long the dragon lasts in ticks before auto-despawn. Default 2400 (2 min) */
    public long getDurationTicks() {
        return durationTicks;
    }

    /** Max HP of the summoned dragon. Default: 500 */
    public double getMaxHealth() {
        return maxHealth;
    }

    /** Base movement speed multiplier. Default: 0.9 */
    public double getBaseSpeed() {
        return baseSpeed;
    }

    /** Lateral strafe speed multiplier relative to base. Default: 0.65 */
    public double getStrafeFactor() {
        return strafeFactor;
    }

    /** Vertical (jump/sneak) speed multiplier. Default: 0.55 */
    public double getVerticalFactor() {
        return verticalFactor;
    }

    /** Nose-down pitch contribution when flying forward. Default: 0.45 */
    public double getPitchFactor() {
        return pitchFactor;
    }

    /** Whether to display a boss bar to the rider. Default: true */
    public boolean isShowBossBar() {
        return showBossBar;
    }

    /** Whether the rider can fire dragon fireballs. Default: true */
    public boolean isFireballEnabled() {
        return fireballEnabled;
    }

    /** Ticks between fireball shots. Default 600 (30s) */
    public long getFireballCooldownTicks() {
        return fireballCooldownTicks;
    }

    /**
     * Whether this dragon lasts indefinitely.
     * When true, #getDurationTicks() is ignored and the dragon
     * will only despawn via an explicit dismissDragon() call, player death,
     * disconnect, or the dragon dying naturally.
     * Default: false
     */
    public boolean isPermanent() { return permanent; }

    public static Builder builder() {
        return new Builder();
    }

    /** Returns a config with all default values */
    public static DragonConfig defaults() {
        return builder().build();
    }

    /** Returns a permanent config — the dragon never times out. */
    public static DragonConfig permanent() {
        return builder().permanent(true).build();
    }

}

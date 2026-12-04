package net.rdevelopment.rdragonride.api;

public class DragonConfig {
    public long durationTicks;
    public double maxHealth;
    public double baseSpeed;
    public double strafeFactor;
    public double verticalFactor;
    public double pitchFactor;
    public boolean showBossBar;
    public boolean fireballEnabled;
    public long fireballCooldownTicks;
    public boolean permanent;

    public DragonConfig(Builder builder) {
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

    public long getDurationTicks() {
        return durationTicks;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public double getBaseSpeed() {
        return baseSpeed;
    }

    public double getStrafeFactor() {
        return strafeFactor;
    }

    public double getVerticalFactor() {
        return verticalFactor;
    }

    public double getPitchFactor() {
        return pitchFactor;
    }

    public boolean isShowBossBar() {
        return showBossBar;
    }

    public boolean isFireballEnabled() {
        return fireballEnabled;
    }

    public long getFireballCooldownTicks() {
        return fireballCooldownTicks;
    }

    public boolean isPermanent() { return permanent; }

    public static Builder builder() {
        return new Builder();
    }

    public static DragonConfig defaults() {
        return builder().build();
    }

    public static DragonConfig permanent() {
        return builder().permanent(true).build();
    }
}

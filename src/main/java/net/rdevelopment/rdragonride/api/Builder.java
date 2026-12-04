package net.rdevelopment.rdragonride.api;

public class Builder {
    public long durationTicks = 2400L;
    public double maxHealth = 500.0;
    public double baseSpeed = 0.9;
    public double strafeFactor = 0.65;
    public double verticalFactor = 0.55;
    public double pitchFactor = 0.45;
    public boolean showBossBar = true;
    public boolean fireballEnabled = true;
    public long fireballCooldownTicks = 600L;
    public boolean permanent;

    public Builder durationTicks(long durationTicks) {
        this.durationTicks = durationTicks;
        return this;
    }

    public Builder maxHealth(double maxHealth) {
        this.maxHealth = maxHealth;
        return this;
    }

    public Builder baseSpeed(double baseSpeed) {
        this.baseSpeed = baseSpeed;
        return this;
    }

    public Builder strafeFactor(double strafeFactor) {
        this.strafeFactor = strafeFactor;
        return this;
    }

    public Builder verticalFactor(double verticalFactor) {
        this.verticalFactor = verticalFactor;
        return this;
    }

    public Builder pitchFactor(double pitchFactor) {
        this.pitchFactor = pitchFactor;
        return this;
    }

    public Builder showBossBar(boolean showBossBar) {
        this.showBossBar = showBossBar;
        return this;
    }

    public Builder fireballEnabled(boolean fireballEnabled) {
        this.fireballEnabled = fireballEnabled;
        return this;
    }

    public Builder fireballCooldownTicks(long fireballCooldownTicks) {
        this.fireballCooldownTicks = fireballCooldownTicks;
        return this;
    }

    public Builder permanent(boolean permanent) {
        this.permanent = permanent;
        return this;
    }

    public DragonConfig build() {
        return new DragonConfig(this);
    }
}

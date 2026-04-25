package net.rdevelopment.rdragonride.api;

/** Builder for DragonConfig. Obtain via DragonConfig#builder() */
public final class Builder {
    long durationTicks = 2400L;
    double maxHealth = 500.0;
    double baseSpeed = 0.9;
    double strafeFactor = 0.65;
    double verticalFactor = 0.55;
    double pitchFactor = 0.45;
    boolean showBossBar = true;
    boolean fireballEnabled = true;
    long fireballCooldownTicks = 600L;
    boolean permanent = false;
    Builder() {}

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

    /**
     * When set to @code true the dragon never expires due to the timer.
     * #durationTicks(long) is then irrelevant (kept for API compat).
     *
     * @see DragonConfig#isPermanent()
     */
    public Builder permanent(boolean permanent) {
        this.permanent = permanent;
        return this;
    }

    public DragonConfig build() {
        return new DragonConfig(this);
    }

}

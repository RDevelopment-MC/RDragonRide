package net.rdevelopment.rdragonride.api;

/** Reason why a rideable dragon was dismissed or despawned */
public enum DismissReason {
    /** The owner manually dismissed it */
    MANUAL,
    /** The dragon's duration timer expired */
    TIMER_EXPIRED,
    /** The dragon was killed by damage */
    DRAGON_DIED,
    /** The owner player died */
    OWNER_DIED,
    /** The owner went offline */
    OWNER_OFFLINE,
    /** Dismissed programmatically via the API */
    API
}
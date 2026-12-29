package sh.aki.boundgrave.grave;

import sh.aki.boundgrave.config.Durations;

/** Expiry and public access both count whole seconds since creation. */
record GraveLifetime(long createdAt, long now) {
    long remaining(long delaySeconds) {
        if (delaySeconds == Durations.NEVER) return Durations.NEVER;
        return Math.max(0, delaySeconds - (now - createdAt) / 1000);
    }
}

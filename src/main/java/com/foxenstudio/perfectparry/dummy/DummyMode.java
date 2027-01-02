package com.foxenstudio.perfectparry.dummy;

import java.util.Locale;

/**
 * Combat mode of the testing dummy.
 *
 * <ul>
 *     <li>{@link #DEFENSIVE}: keeps its shield ready, chases slowly, never starts an attack.</li>
 *     <li>{@link #AGGRESSIVE}: chases and attacks, never raises its shield.</li>
 *     <li>{@link #BALANCED}: raises its shield against threats and attacks when possible.</li>
 *     <li>{@link #PASSIVE}: stands still, no shield, no attacks.</li>
 *     <li>{@link #TRAINING}: attacks with real animations but deals no damage. The training
 *     sub-mode selects aggressive (no shield) or defensive (shield + parry) behaviour.</li>
 * </ul>
 */
public enum DummyMode {
    DEFENSIVE("defensive"),
    AGGRESSIVE("aggressive"),
    BALANCED("balanced"),
    PASSIVE("passive"),
    TRAINING("training");

    private final String id;

    DummyMode(String id) {
        this.id = id;
    }

    public String getId() {
        return this.id;
    }

    /** Lenient lookup by id; unknown ids fall back to {@link #BALANCED}. */
    public static DummyMode fromId(String id) {
        if (id != null) {
            String normalized = id.trim().toLowerCase(Locale.ROOT);
            for (DummyMode mode : values()) {
                if (mode.id.equals(normalized) || mode.name().equalsIgnoreCase(normalized)) {
                    return mode;
                }
            }
        }
        return BALANCED;
    }
}

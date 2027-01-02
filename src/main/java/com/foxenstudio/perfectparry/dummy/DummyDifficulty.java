package com.foxenstudio.perfectparry.dummy;

import com.google.gson.annotations.SerializedName;

/**
 * Difficulty of the testing dummy. Difficulty changes the dummy's parry timing window, its
 * equipment tier (leather to enchanted netherite) and its attack damage; it never changes the
 * server's gameplay configuration.
 */
public enum DummyDifficulty {
    @SerializedName("easy")
    EASY("easy", 2.0, 0.75),
    @SerializedName("normal")
    NORMAL("normal", 1.0, 1.0),
    @SerializedName("hard")
    HARD("hard", 0.5, 1.25),
    @SerializedName("expert")
    EXPERT("expert", 0.4, 1.5);

    private final String id;
    private final double windowMultiplier;
    private final double damageMultiplier;

    DummyDifficulty(String id, double windowMultiplier, double damageMultiplier) {
        this.id = id;
        this.windowMultiplier = windowMultiplier;
        this.damageMultiplier = damageMultiplier;
    }

    public String getId() {
        return this.id;
    }

    public double getWindowMultiplier() {
        return this.windowMultiplier;
    }

    /** Multiplier applied to the configured dummy attack damage. */
    public double getDamageMultiplier() {
        return this.damageMultiplier;
    }

    /**
     * Scales the server's standard parry window for the dummy.
     * The result is always at least 1 tick.
     */
    public int adjustWindow(int standardWindowTicks) {
        int base = Math.max(1, standardWindowTicks);
        return Math.max(1, (int) Math.round(base * this.windowMultiplier));
    }

    /** Lenient lookup by id; unknown ids fall back to {@link #NORMAL}. */
    public static DummyDifficulty fromId(String id) {
        if (id != null) {
            String normalized = id.trim().toLowerCase(java.util.Locale.ROOT);
            for (DummyDifficulty difficulty : values()) {
                if (difficulty.id.equals(normalized) || difficulty.name().equalsIgnoreCase(normalized)) {
                    return difficulty;
                }
            }
        }
        return NORMAL;
    }
}

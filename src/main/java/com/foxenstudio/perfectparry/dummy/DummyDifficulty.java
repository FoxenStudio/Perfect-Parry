package com.foxenstudio.perfectparry.dummy;

import com.google.gson.annotations.SerializedName;

/**
 * Difficulty of the testing dummy. Difficulty only changes the dummy's parry timing window; it
 * never changes the server's gameplay configuration.
 */
public enum DummyDifficulty {
    @SerializedName("easy")
    EASY("easy", 2.0),
    @SerializedName("normal")
    NORMAL("normal", 1.0),
    @SerializedName("hard")
    HARD("hard", 0.5);

    private final String id;
    private final double windowMultiplier;

    DummyDifficulty(String id, double windowMultiplier) {
        this.id = id;
        this.windowMultiplier = windowMultiplier;
    }

    public String getId() {
        return this.id;
    }

    public double getWindowMultiplier() {
        return this.windowMultiplier;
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

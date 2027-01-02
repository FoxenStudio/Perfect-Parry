package com.foxenstudio.perfectparry.network;

/** Gameplay results that the server reports to the affected client(s) for presentation. */
public enum FeedbackKind {
    /** The defender performed a melee Perfect Parry ({@code value} = stun ticks applied to the attacker). */
    PERFECT_PARRY(0),
    /** The defender performed a Perfect Parry and reflected an arrow. */
    PERFECT_PARRY_PROJECTILE(1),
    /** The defender performed a Perfect Parry against a mace ({@code value} = interruption ticks). */
    PERFECT_PARRY_MACE(2),
    /** The attacker's melee attack was parried and the attacker is stunned ({@code value} = stun ticks). */
    ATTACK_STUNNED(3),
    /** The attacker's mace attack was parried, the attacker was knocked back ({@code value} = interruption ticks). */
    MACE_BOUNCED(4),
    /** The player triggered the shield spam penalty ({@code value} = penalty ticks). */
    SHIELD_PENALTY(5),
    /** The defender's shield was disabled by a Perfect Parry ({@code value} = disable ticks). */
    SHIELD_DISABLED(6),
    /** A mace broke the defender's shield ({@code value} = disable ticks). */
    MACE_SHIELD_BROKEN(7);

    private final int id;

    FeedbackKind(int id) {
        this.id = id;
    }

    public int getId() {
        return this.id;
    }

    public static FeedbackKind fromId(int id) {
        for (FeedbackKind kind : values()) {
            if (kind.id == id) {
                return kind;
            }
        }
        return null;
    }
}

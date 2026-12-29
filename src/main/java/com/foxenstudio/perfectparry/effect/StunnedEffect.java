package com.foxenstudio.perfectparry.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/**
 * "Stunned" status effect. While a player has this effect they cannot act (no attack, no item or
 * block interaction, no shield raise, no block breaking, no movement or jumping) and the
 * first-person camera shakes. The camera offset is applied per frame and never stored, so the view
 * returns to normal as soon as the effect ends.
 */
public class StunnedEffect extends StatusEffect {
    /** Placeholder icon tint color (the icon itself is a placeholder texture). */
    public static final int COLOR = 0x7A5C3E;

    public StunnedEffect() {
        super(StatusEffectCategory.HARMFUL, COLOR);
    }
}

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
    /** Icon tint color matching the supplied swirl-and-stars artwork (light grey/white). */
    public static final int COLOR = 0xE6E6E6;

    public StunnedEffect() {
        super(StatusEffectCategory.HARMFUL, COLOR);
    }
}

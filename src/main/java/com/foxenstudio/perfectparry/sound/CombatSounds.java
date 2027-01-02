package com.foxenstudio.perfectparry.sound;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.config.ParryConfigManager;
import com.foxenstudio.perfectparry.parry.ParryRules;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Centralized combat sound playback.
 *
 * <p>Every combat sound is played from here so categories, volume scaling and the
 * enable switches live in one place. All sounds use {@link SoundCategory#PLAYERS} so they
 * respect the player's sound slider and never bypass a muted client. Each method is called
 * once per resolved combat event (no per-tick looping).</p>
 */
public final class CombatSounds {
    /** Sound for the shield spam penalty (requested: vanilla player_breathe). */
    private static final SoundEvent SHIELD_SPAM = SoundEvents.ENTITY_PLAYER_BREATH;
    /** Sound for a successful Perfect Parry (bright bell ping). */
    private static final SoundEvent PERFECT_PARRY = SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
    /** Sound for a Stunned effect being applied (drowning hurt). */
    private static final SoundEvent STUN_ACTIVATE = SoundEvents.ENTITY_PLAYER_HURT_DROWN;
    /** Sound for a mace breaking a shield (vanilla shield break sound). */
    private static final SoundEvent MACE_SHIELD_BREAK = SoundEvents.ITEM_SHIELD_BREAK;

    private CombatSounds() {
    }

    public static void playPerfectParry(LivingEntity defender) {
        ParryConfig config = ParryConfigManager.get();
        if (config.parrySoundEnabled) {
            play(defender, PERFECT_PARRY, 0.9F, 1.6F);
        }
    }

    public static void playStun(LivingEntity target) {
        ParryConfig config = ParryConfigManager.get();
        if (config.stunSoundEnabled) {
            play(target, STUN_ACTIVATE, 0.8F, 1.0F);
        }
    }

    public static void playShieldSpamPenalty(LivingEntity player) {
        ParryConfig config = ParryConfigManager.get();
        if (config.shieldSpamSoundEnabled) {
            play(player, SHIELD_SPAM, 0.9F, 1.0F);
        }
    }

    public static void playMaceShieldBreak(LivingEntity defender) {
        ParryConfig config = ParryConfigManager.get();
        if (config.maceShieldBreakSoundEnabled) {
            play(defender, MACE_SHIELD_BREAK, 1.0F, 1.0F);
        }
    }

    /** Plays a sound at the entity's position, scaled by the configured global sound volume. */
    private static void play(LivingEntity center, SoundEvent sound, float volume, float pitch) {
        if (center == null || sound == null) {
            return;
        }
        ParryConfig config = ParryConfigManager.get();
        if (!config.combatSoundsEnabled || config.soundVolume <= 0.0) {
            return;
        }
        if (!(center.getWorld() instanceof ServerWorld world)) {
            return;
        }
        float scaled = (float) ParryRules.clamp(volume * config.soundVolume, 0.0, 4.0);
        if (scaled <= 0.0F || !Float.isFinite(scaled)) {
            return;
        }
        world.playSound(null, center.getX(), center.getY(), center.getZ(), sound, SoundCategory.PLAYERS,
                scaled, pitch);
    }
}

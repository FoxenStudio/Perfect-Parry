package com.foxenstudio.perfectparry.integration;

import com.foxenstudio.perfectparry.config.ClientPreferences;
import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.config.ParryConfigManager;
import com.foxenstudio.perfectparry.dummy.DummyDifficulty;
import com.foxenstudio.perfectparry.dummy.DummyMode;
import com.foxenstudio.perfectparry.network.ClientConfigCache;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Builds the Cloth Config screen.
 *
 * <p>Singleplayer: edits a copy of the integrated server's configuration. Saving validates, writes
 * {@code config/perfect_parry.json} and synchronizes the result.</p>
 *
 * <p>Multiplayer: the screen is read-only and shows the configuration synchronized by the server.
 * Clients cannot change server gameplay settings.</p>
 */
public final class ConfigScreens {
    private ConfigScreens() {
    }

    public static Screen create(Screen parent) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean editable = client.isInSingleplayer() && client.getServer() != null;

        ParryConfig working = editable ? ParryConfigManager.get().copy() : ClientConfigCache.get().copy();
        boolean[] showActionBarFeedback = {ClientPreferences.get().showActionBarFeedback};

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.translatable(editable ? "perfect_parry.config.title" : "perfect_parry.config.title_readonly"))
                .setEditable(editable);
        ConfigEntryBuilder eb = builder.entryBuilder();

        // ---------------- General ----------------
        ConfigCategory general = builder.getOrCreateCategory(Text.translatable("perfect_parry.config.category.general"));
        general.addEntry(eb.startBooleanToggle(label("parry_enabled"), working.parryEnabled)
                .setDefaultValue(true).setTooltip(tooltip("parry_enabled"))
                .setSaveConsumer(v -> working.parryEnabled = v).build());
        general.addEntry(eb.startIntSlider(label("parry_window_ticks"), working.parryWindowTicks,
                        ParryConfig.PARRY_WINDOW_MIN, ParryConfig.PARRY_WINDOW_MAX)
                .setDefaultValue(8).setTooltip(tooltip("parry_window_ticks"))
                .setSaveConsumer(v -> working.parryWindowTicks = v).build());
        general.addEntry(eb.startIntSlider(label("ping_tolerance_ticks"), working.pingToleranceTicks,
                        ParryConfig.PING_TOLERANCE_MIN, ParryConfig.PING_TOLERANCE_MAX)
                .setDefaultValue(4).setTooltip(tooltip("ping_tolerance_ticks"))
                .setSaveConsumer(v -> working.pingToleranceTicks = v).build());
        general.addEntry(eb.startBooleanToggle(label("feedback_messages_enabled"), working.feedbackMessagesEnabled)
                .setDefaultValue(true).setTooltip(tooltip("feedback_messages_enabled"))
                .setSaveConsumer(v -> working.feedbackMessagesEnabled = v).build());
        general.addEntry(eb.startEnumSelector(label("dummy_default_difficulty"), DummyDifficulty.class, working.dummyDefaultDifficulty)
                .setDefaultValue(DummyDifficulty.NORMAL).setTooltip(tooltip("dummy_default_difficulty"))
                .setSaveConsumer(v -> working.dummyDefaultDifficulty = v).build());

        // ---------------- Projectiles ----------------
        ConfigCategory projectiles = builder.getOrCreateCategory(Text.translatable("perfect_parry.config.category.projectiles"));
        projectiles.addEntry(eb.startBooleanToggle(label("projectile_reflection_enabled"), working.projectileReflectionEnabled)
                .setDefaultValue(true).setTooltip(tooltip("projectile_reflection_enabled"))
                .setSaveConsumer(v -> working.projectileReflectionEnabled = v).build());
        projectiles.addEntry(eb.startDoubleField(label("projectile_speed_multiplier"), working.projectileSpeedMultiplier)
                .setMin(ParryConfig.PROJECTILE_SPEED_MIN).setMax(ParryConfig.PROJECTILE_SPEED_MAX)
                .setDefaultValue(1.0).setTooltip(tooltip("projectile_speed_multiplier"))
                .setSaveConsumer(v -> working.projectileSpeedMultiplier = v).build());
        projectiles.addEntry(eb.startDoubleField(label("arrow_damage_bonus"), working.arrowDamageBonus)
                .setMin(ParryConfig.ARROW_BONUS_MIN).setMax(ParryConfig.ARROW_BONUS_MAX)
                .setDefaultValue(2.0).setTooltip(tooltip("arrow_damage_bonus"))
                .setSaveConsumer(v -> working.arrowDamageBonus = v).build());
        projectiles.addEntry(eb.startDoubleField(label("max_arrow_bonus"), working.maxArrowBonus)
                .setMin(ParryConfig.MAX_ARROW_BONUS_MIN).setMax(ParryConfig.MAX_ARROW_BONUS_MAX)
                .setDefaultValue(4.0).setTooltip(tooltip("max_arrow_bonus"))
                .setSaveConsumer(v -> working.maxArrowBonus = v).build());
        projectiles.addEntry(eb.startIntSlider(label("normal_block_damage_reduction"),
                        (int) Math.round(working.normalBlockDamageReduction * 100.0), 0, 100)
                .setDefaultValue(100).setTooltip(tooltip("normal_block_damage_reduction"))
                .setSaveConsumer(v -> working.normalBlockDamageReduction = v / 100.0).build());

        // ---------------- Melee ----------------
        ConfigCategory melee = builder.getOrCreateCategory(Text.translatable("perfect_parry.config.category.melee"));
        melee.addEntry(eb.startDoubleField(label("stun_multiplier"), working.stunMultiplier)
                .setMin(ParryConfig.STUN_MULTIPLIER_MIN).setMax(ParryConfig.STUN_MULTIPLIER_MAX)
                .setDefaultValue(4.0).setTooltip(tooltip("stun_multiplier"))
                .setSaveConsumer(v -> working.stunMultiplier = v).build());
        melee.addEntry(eb.startIntSlider(label("min_stun_ticks"), working.minStunTicks,
                        ParryConfig.MIN_STUN_MIN, ParryConfig.MIN_STUN_MAX)
                .setDefaultValue(24).setTooltip(tooltip("min_stun_ticks"))
                .setSaveConsumer(v -> working.minStunTicks = v).build());
        melee.addEntry(eb.startIntSlider(label("max_stun_ticks"), working.maxStunTicks,
                        ParryConfig.MAX_STUN_MIN, ParryConfig.MAX_STUN_MAX)
                .setDefaultValue(24).setTooltip(tooltip("max_stun_ticks"))
                .setSaveConsumer(v -> working.maxStunTicks = v).build());
        melee.addEntry(eb.startBooleanToggle(label("stun_effect_enabled"), working.stunEffectEnabled)
                .setDefaultValue(true).setTooltip(tooltip("stun_effect_enabled"))
                .setSaveConsumer(v -> working.stunEffectEnabled = v).build());
        melee.addEntry(eb.startDoubleField(label("shield_disable_multiplier"), working.shieldDisableMultiplier)
                .setMin(ParryConfig.SHIELD_DISABLE_MULTIPLIER_MIN).setMax(ParryConfig.SHIELD_DISABLE_MULTIPLIER_MAX)
                .setDefaultValue(8.0).setTooltip(tooltip("shield_disable_multiplier"))
                .setSaveConsumer(v -> working.shieldDisableMultiplier = v).build());
        melee.addEntry(eb.startIntSlider(label("min_shield_disable_ticks"), working.minShieldDisableTicks,
                        ParryConfig.SHIELD_DISABLE_MIN_MIN, ParryConfig.SHIELD_DISABLE_MIN_MAX)
                .setDefaultValue(20).setTooltip(tooltip("min_shield_disable_ticks"))
                .setSaveConsumer(v -> working.minShieldDisableTicks = v).build());
        melee.addEntry(eb.startIntSlider(label("max_shield_disable_ticks"), working.maxShieldDisableTicks,
                        ParryConfig.SHIELD_DISABLE_MAX_MIN, ParryConfig.SHIELD_DISABLE_MAX_MAX)
                .setDefaultValue(160).setTooltip(tooltip("max_shield_disable_ticks"))
                .setSaveConsumer(v -> working.maxShieldDisableTicks = v).build());
        melee.addEntry(eb.startBooleanToggle(label("mace_interaction_enabled"), working.maceInteractionEnabled)
                .setDefaultValue(true).setTooltip(tooltip("mace_interaction_enabled"))
                .setSaveConsumer(v -> working.maceInteractionEnabled = v).build());
        melee.addEntry(eb.startDoubleField(label("mace_knockback_strength"), working.maceKnockbackStrength)
                .setMin(ParryConfig.MACE_KNOCKBACK_MIN).setMax(ParryConfig.MACE_KNOCKBACK_MAX)
                .setDefaultValue(2.0).setTooltip(tooltip("mace_knockback_strength"))
                .setSaveConsumer(v -> working.maceKnockbackStrength = v).build());
        melee.addEntry(eb.startIntSlider(label("mace_interruption_ticks"), working.maceInterruptionTicks,
                        ParryConfig.MACE_INTERRUPTION_MIN, ParryConfig.MACE_INTERRUPTION_MAX)
                .setDefaultValue(40).setTooltip(tooltip("mace_interruption_ticks"))
                .setSaveConsumer(v -> working.maceInterruptionTicks = v).build());
        melee.addEntry(eb.startBooleanToggle(label("mace_shield_break_enabled"), working.maceShieldBreakEnabled)
                .setDefaultValue(true).setTooltip(tooltip("mace_shield_break_enabled"))
                .setSaveConsumer(v -> working.maceShieldBreakEnabled = v).build());
        melee.addEntry(eb.startIntSlider(label("mace_shield_break_min_ticks"), working.maceShieldBreakMinTicks,
                        ParryConfig.MACE_SHIELD_BREAK_MIN_TICKS, ParryConfig.MACE_SHIELD_BREAK_MAX_TICKS)
                .setDefaultValue(40).setTooltip(tooltip("mace_shield_break_min_ticks"))
                .setSaveConsumer(v -> working.maceShieldBreakMinTicks = v).build());
        melee.addEntry(eb.startIntSlider(label("mace_shield_break_max_ticks"), working.maceShieldBreakMaxTicks,
                        ParryConfig.MACE_SHIELD_BREAK_MIN_TICKS, ParryConfig.MACE_SHIELD_BREAK_MAX_TICKS)
                .setDefaultValue(160).setTooltip(tooltip("mace_shield_break_max_ticks"))
                .setSaveConsumer(v -> working.maceShieldBreakMaxTicks = v).build());
        melee.addEntry(eb.startDoubleField(label("mace_shield_break_fall_half_distance"), working.maceShieldBreakFallHalfDistance)
                .setMin(ParryConfig.MACE_FALL_HALF_MIN).setMax(ParryConfig.MACE_FALL_HALF_MAX)
                .setDefaultValue(5.0).setTooltip(tooltip("mace_shield_break_fall_half_distance"))
                .setSaveConsumer(v -> working.maceShieldBreakFallHalfDistance = v).build());
        melee.addEntry(eb.startDoubleField(label("mace_shield_break_durability_weight"), working.maceShieldBreakDurabilityWeight)
                .setMin(ParryConfig.MACE_DURABILITY_WEIGHT_MIN).setMax(ParryConfig.MACE_DURABILITY_WEIGHT_MAX)
                .setDefaultValue(0.3).setTooltip(tooltip("mace_shield_break_durability_weight"))
                .setSaveConsumer(v -> working.maceShieldBreakDurabilityWeight = v).build());

        // ---------------- Shield spam penalty ----------------
        ConfigCategory spam = builder.getOrCreateCategory(Text.translatable("perfect_parry.config.category.shield_spam"));
        spam.addEntry(eb.startIntSlider(label("shield_spam_threshold"), working.shieldSpamThreshold,
                        ParryConfig.SPAM_THRESHOLD_MIN, ParryConfig.SPAM_THRESHOLD_MAX)
                .setDefaultValue(5).setTooltip(tooltip("shield_spam_threshold"))
                .setSaveConsumer(v -> working.shieldSpamThreshold = v).build());
        spam.addEntry(eb.startIntSlider(label("shield_spam_window_ticks"), working.shieldSpamWindowTicks,
                        ParryConfig.SPAM_WINDOW_MIN, ParryConfig.SPAM_WINDOW_MAX)
                .setDefaultValue(40).setTooltip(tooltip("shield_spam_window_ticks"))
                .setSaveConsumer(v -> working.shieldSpamWindowTicks = v).build());
        spam.addEntry(eb.startIntSlider(label("shield_spam_min_hold_ticks"), working.shieldSpamMinHoldTicks,
                        ParryConfig.SPAM_MIN_HOLD_MIN, ParryConfig.SPAM_MIN_HOLD_MAX)
                .setDefaultValue(8).setTooltip(tooltip("shield_spam_min_hold_ticks"))
                .setSaveConsumer(v -> working.shieldSpamMinHoldTicks = v).build());
        spam.addEntry(eb.startDoubleField(label("shield_penalty_multiplier"), working.shieldPenaltyMultiplier)
                .setMin(ParryConfig.PENALTY_MULTIPLIER_MIN).setMax(ParryConfig.PENALTY_MULTIPLIER_MAX)
                .setDefaultValue(0.5).setTooltip(tooltip("shield_penalty_multiplier"))
                .setSaveConsumer(v -> working.shieldPenaltyMultiplier = v).build());

        // ---------------- Dummy AI ----------------
        ConfigCategory dummy = builder.getOrCreateCategory(Text.translatable("perfect_parry.config.category.dummy"));
        dummy.addEntry(eb.startBooleanToggle(label("dummy_ai_enabled"), working.dummyAiEnabled)
                .setDefaultValue(true).setTooltip(tooltip("dummy_ai_enabled"))
                .setSaveConsumer(v -> working.dummyAiEnabled = v).build());
        dummy.addEntry(eb.startEnumSelector(label("dummy_default_mode"), DummyMode.class, working.dummyDefaultMode)
                .setDefaultValue(DummyMode.BALANCED).setTooltip(tooltip("dummy_default_mode"))
                .setSaveConsumer(v -> working.dummyDefaultMode = v).build());
        dummy.addEntry(eb.startDoubleField(label("dummy_attack_damage"), working.dummyAttackDamage)
                .setMin(ParryConfig.DUMMY_ATTACK_DAMAGE_MIN).setMax(ParryConfig.DUMMY_ATTACK_DAMAGE_MAX)
                .setDefaultValue(4.0).setTooltip(tooltip("dummy_attack_damage"))
                .setSaveConsumer(v -> working.dummyAttackDamage = v).build());
        dummy.addEntry(eb.startIntSlider(label("dummy_attack_cooldown_ticks"), working.dummyAttackCooldownTicks,
                        ParryConfig.DUMMY_ATTACK_COOLDOWN_MIN, ParryConfig.DUMMY_ATTACK_COOLDOWN_MAX)
                .setDefaultValue(20).setTooltip(tooltip("dummy_attack_cooldown_ticks"))
                .setSaveConsumer(v -> working.dummyAttackCooldownTicks = v).build());
        dummy.addEntry(eb.startDoubleField(label("dummy_aggro_range"), working.dummyAggroRange)
                .setMin(ParryConfig.DUMMY_AGGRO_RANGE_MIN).setMax(ParryConfig.DUMMY_AGGRO_RANGE_MAX)
                .setDefaultValue(16.0).setTooltip(tooltip("dummy_aggro_range"))
                .setSaveConsumer(v -> working.dummyAggroRange = v).build());

        // ---------------- Combat sounds ----------------
        ConfigCategory sounds = builder.getOrCreateCategory(Text.translatable("perfect_parry.config.category.sounds"));
        sounds.addEntry(eb.startBooleanToggle(label("combat_sounds_enabled"), working.combatSoundsEnabled)
                .setDefaultValue(true).setTooltip(tooltip("combat_sounds_enabled"))
                .setSaveConsumer(v -> working.combatSoundsEnabled = v).build());
        sounds.addEntry(eb.startDoubleField(label("sound_volume"), working.soundVolume)
                .setMin(ParryConfig.SOUND_VOLUME_MIN).setMax(ParryConfig.SOUND_VOLUME_MAX)
                .setDefaultValue(1.0).setTooltip(tooltip("sound_volume"))
                .setSaveConsumer(v -> working.soundVolume = v).build());
        sounds.addEntry(eb.startBooleanToggle(label("parry_sound_enabled"), working.parrySoundEnabled)
                .setDefaultValue(true).setTooltip(tooltip("parry_sound_enabled"))
                .setSaveConsumer(v -> working.parrySoundEnabled = v).build());
        sounds.addEntry(eb.startBooleanToggle(label("stun_sound_enabled"), working.stunSoundEnabled)
                .setDefaultValue(true).setTooltip(tooltip("stun_sound_enabled"))
                .setSaveConsumer(v -> working.stunSoundEnabled = v).build());
        sounds.addEntry(eb.startBooleanToggle(label("shield_spam_sound_enabled"), working.shieldSpamSoundEnabled)
                .setDefaultValue(true).setTooltip(tooltip("shield_spam_sound_enabled"))
                .setSaveConsumer(v -> working.shieldSpamSoundEnabled = v).build());
        sounds.addEntry(eb.startBooleanToggle(label("mace_shield_break_sound_enabled"), working.maceShieldBreakSoundEnabled)
                .setDefaultValue(true).setTooltip(tooltip("mace_shield_break_sound_enabled"))
                .setSaveConsumer(v -> working.maceShieldBreakSoundEnabled = v).build());

        // ---------------- Local presentation (singleplayer only, never a gameplay setting) ----------------
        if (editable) {
            ConfigCategory local = builder.getOrCreateCategory(Text.translatable("perfect_parry.config.category.client"));
            local.addEntry(eb.startBooleanToggle(label("show_action_bar_feedback"), showActionBarFeedback[0])
                    .setDefaultValue(true).setTooltip(tooltip("show_action_bar_feedback"))
                    .setSaveConsumer(v -> showActionBarFeedback[0] = v).build());

            builder.setSavingRunnable(() -> {
                ParryConfigManager.apply(working);
                ClientPreferences preferences = ClientPreferences.get();
                preferences.showActionBarFeedback = showActionBarFeedback[0];
                ClientPreferences.save();
            });
        }

        return builder.build();
    }

    private static Text label(String key) {
        return Text.translatable("perfect_parry.config." + key);
    }

    private static Text[] tooltip(String key) {
        return new Text[]{Text.translatable("perfect_parry.config." + key + ".tooltip")};
    }
}

package com.foxenstudio.perfectparry.parry;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.config.ParryConfigManager;
import com.foxenstudio.perfectparry.dummy.ParryDummyEntity;
import com.foxenstudio.perfectparry.mace.MaceParryHandler;
import com.foxenstudio.perfectparry.mace.MaceShieldBreakHandler;
import com.foxenstudio.perfectparry.melee.MeleeParryHandler;
import com.foxenstudio.perfectparry.network.FeedbackKind;
import com.foxenstudio.perfectparry.network.ModNetworking;
import com.foxenstudio.perfectparry.projectile.ProjectileReflection;
import com.foxenstudio.perfectparry.sound.CombatSounds;
import com.foxenstudio.perfectparry.stun.StunManager;
import com.foxenstudio.perfectparry.util.ShieldUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative Perfect Parry resolver. This is the single entry point used for players and
 * for the testing dummy.
 *
 * <p>Melee and projectile decisions are made in {@link #onAllowDamage}, which is called from Fabric's
 * {@code ServerLivingEntityEvents.ALLOW_DAMAGE} before any damage is applied. Returning {@code false}
 * cancels the vanilla damage handling entirely, so no damage, knockback or shield durability loss
 * happens for a Perfect Parry.</p>
 */
public final class ParryService {
    private static final Map<UUID, ParryState> PLAYER_STATES = new HashMap<>();
    /**
     * Shield disables that must be applied after the current damage call finishes. Used by the mace
     * shield break so vanilla still blocks the hit that broke the shield, then the shield drops.
     */
    private static final Map<LivingEntity, PendingShieldDisable> PENDING_SHIELD_DISABLES = new LinkedHashMap<>();

    private record PendingShieldDisable(int ticks, FeedbackKind feedbackKind) {
    }

    private ParryService() {
    }

    // ------------------------------------------------------------------
    // Player lifecycle
    // ------------------------------------------------------------------

    public static void onPlayerJoin(ServerPlayerEntity player) {
        PLAYER_STATES.put(player.getUuid(), new ParryState());
        StunManager.clear(player);
    }

    public static void onPlayerLeave(ServerPlayerEntity player) {
        PLAYER_STATES.remove(player.getUuid());
        StunManager.clear(player);
    }

    public static void onPlayerRespawn(ServerPlayerEntity player) {
        // Death and respawn clear raise state, cooldowns and stun so nothing leaks into the new life.
        PLAYER_STATES.put(player.getUuid(), new ParryState());
        StunManager.clear(player);
    }

    public static void onServerStopped() {
        PLAYER_STATES.clear();
        PENDING_SHIELD_DISABLES.clear();
    }

    /**
     * Returns the parry state of a participant. Players keep their state in a server-side map, the
     * testing dummy keeps it in its entity. Other entities are not parry participants ({@code null}).
     */
    @Nullable
    public static ParryState getState(LivingEntity entity) {
        if (entity instanceof ParryDummyEntity dummy) {
            return dummy.getParryState();
        }
        if (entity instanceof ServerPlayerEntity player) {
            return PLAYER_STATES.computeIfAbsent(player.getUuid(), id -> new ParryState());
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Server tick
    // ------------------------------------------------------------------

    public static void onServerTick(MinecraftServer server) {
        applyPendingShieldDisables();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            syncShieldState(player, player.getWorld().getTime());
        }
    }

    /** Applies shield disables that were queued after the previous damage call (mace shield break). */
    private static void applyPendingShieldDisables() {
        if (PENDING_SHIELD_DISABLES.isEmpty()) {
            return;
        }
        Map<LivingEntity, PendingShieldDisable> pending = new LinkedHashMap<>(PENDING_SHIELD_DISABLES);
        PENDING_SHIELD_DISABLES.clear();
        for (Map.Entry<LivingEntity, PendingShieldDisable> entry : pending.entrySet()) {
            LivingEntity entity = entry.getKey();
            if (entity == null || entity.isRemoved()) {
                continue;
            }
            ShieldUtils.disableShield(entity, entry.getValue().ticks(), entry.getValue().feedbackKind());
        }
    }

    /**
     * Updates shield use and the spam tracker for one participant. Called every tick for players
     * (server tick) and for the testing dummy (dummy brain), and once more directly before a hit is
     * evaluated, so a shield raised in the same tick as the hit is still detected.
     *
     * @return the penalty duration in ticks when a shield spam penalty was triggered, otherwise 0
     */
    public static int syncShieldState(LivingEntity entity, long now) {
        ParryState state = getState(entity);
        if (state == null) {
            return 0;
        }
        ParryConfig config = ParryConfigManager.get();
        boolean using = ShieldUtils.isUsingShield(entity);
        int penaltyTicks = state.updateShieldUse(using, now,
                config.shieldSpamThreshold, config.shieldSpamWindowTicks, config.shieldSpamMinHoldTicks,
                ParryRules.shieldPenaltyTicks(config.shieldPenaltyMultiplier));
        if (penaltyTicks > 0) {
            applyShieldPenalty(entity, penaltyTicks);
        }
        return penaltyTicks;
    }

    private static void queueShieldDisable(LivingEntity defender, int ticks, FeedbackKind feedbackKind) {
        PendingShieldDisable existing = PENDING_SHIELD_DISABLES.get(defender);
        int merged = existing == null ? ticks : Math.max(existing.ticks(), ticks);
        PENDING_SHIELD_DISABLES.put(defender, new PendingShieldDisable(merged, feedbackKind));
    }

    private static void applyShieldPenalty(LivingEntity entity, int penaltyTicks) {
        if (entity instanceof ServerPlayerEntity player) {
            // Same mechanism vanilla uses for axe disables: a shield item cooldown.
            player.getItemCooldownManager().set(Items.SHIELD, penaltyTicks);
            player.clearActiveItem();
            ModNetworking.sendFeedback(player, FeedbackKind.SHIELD_PENALTY, penaltyTicks);
        } else if (entity instanceof ParryDummyEntity dummy) {
            dummy.clearActiveItem();
        }
        CombatSounds.playShieldSpamPenalty(entity);
    }

    // ------------------------------------------------------------------
    // Combat entry points
    // ------------------------------------------------------------------

    /**
     * Blocks melee attacks initiated by a stunned player. Returning {@code FAIL} cancels the attack
     * before the server processes it.
     */
    public static ActionResult onAttackEntity(PlayerEntity player, World world, Hand hand, Entity target,
                                              @Nullable EntityHitResult hitResult) {
        if (StunManager.isStunned(player)) {
            return ActionResult.FAIL;
        }
        return ActionResult.PASS;
    }

    /** A stunned player cannot use items (shield raise, food, potions, place blocks with items, ...). */
    public static TypedActionResult<ItemStack> onUseItem(PlayerEntity player, World world, Hand hand) {
        if (StunManager.isStunned(player)) {
            return TypedActionResult.fail(player.getStackInHand(hand));
        }
        return TypedActionResult.pass(player.getStackInHand(hand));
    }

    /** A stunned player cannot use blocks (doors, buttons, chests, ...). */
    public static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) {
        if (StunManager.isStunned(player)) {
            return ActionResult.FAIL;
        }
        return ActionResult.PASS;
    }

    /** A stunned player cannot interact with entities. */
    public static ActionResult onUseEntity(PlayerEntity player, World world, Hand hand, Entity entity,
                                           @Nullable EntityHitResult hitResult) {
        if (StunManager.isStunned(player)) {
            return ActionResult.FAIL;
        }
        return ActionResult.PASS;
    }

    /** A stunned player cannot break blocks. */
    public static boolean onBlockBreak(World world, PlayerEntity player, BlockPos pos, BlockState state,
                                       @Nullable BlockEntity blockEntity) {
        return !StunManager.isStunned(player);
    }

    /**
     * Called by Fabric's {@code ALLOW_DAMAGE} event at the start of {@code LivingEntity#damage},
     * before armor, shields or any other mitigation and before any damage is applied.
     *
     * @return {@code true} to let vanilla handle the damage, {@code false} to cancel it
     */
    public static boolean onAllowDamage(LivingEntity defender, DamageSource source, float amount) {
        if (ResidualDamageGuard.isBypassing()) {
            return true;
        }
        if (defender.getWorld().isClient()) {
            return true;
        }

        ParryConfig config = ParryConfigManager.get();
        ParryState state = getState(defender);
        if (state == null) {
            return true;
        }

        long now = defender.getWorld().getTime();
        syncShieldState(defender, now);

        Entity direct = source.getSource();

        // A stunned player cannot land melee attacks, even if the attack packet slipped through.
        if (direct instanceof PlayerEntity attacker && attacker != defender && source.getAttacker() == attacker
                && StunManager.isStunned(attacker)) {
            return false;
        }

        if (!state.isUsingShield()) {
            return true;
        }

        boolean inFront = ShieldUtils.isSourceInFront(defender, source);
        boolean timingOk = config.parryEnabled && inFront && state.canParry(now, allowedWindowTicks(defender, config));

        // 1) Perfect Parry against arrows. With reflection disabled the parry still blocks the
        //    arrow cleanly (vanilla deflect/bounce, no reflection and no damage bonus).
        if (timingOk && direct instanceof PersistentProjectileEntity projectile
                && ProjectileReflection.isReflectableArrow(projectile)) {
            boolean reflected = config.projectileReflectionEnabled
                    && ProjectileReflection.armReflection(projectile, defender, config);
            state.consumeParry();
            state.noteEffectiveBlock();
            CombatSounds.playPerfectParry(defender);
            ModNetworking.sendFeedback(defender,
                    reflected ? FeedbackKind.PERFECT_PARRY_PROJECTILE : FeedbackKind.PERFECT_PARRY, 0);
            return false;
        }

        // 2) Perfect Parry against direct melee attacks (mace or general melee).
        if (timingOk && isDirectMelee(source, defender)) {
            LivingEntity attacker = (LivingEntity) direct;
            boolean mace = config.maceInteractionEnabled && MaceParryHandler.isMaceAttack(attacker);
            state.consumeParry();
            state.noteEffectiveBlock();
            CombatSounds.playPerfectParry(defender);
            if (mace) {
                MaceParryHandler.onParried(defender, attacker, amount, config);
            } else {
                MeleeParryHandler.onParried(defender, attacker, amount, config);
            }
            return false;
        }

        // 2b) Mace shield break: a mace that hits a raised shield without a Perfect Parry disables
        //     the shield, like an axe. Duration scales with fall distance and shield durability.
        if (config.maceShieldBreakEnabled && isDirectMelee(source, defender)
                && MaceParryHandler.isMaceAttack((LivingEntity) direct) && defender.blockedByShield(source)) {
            int breakTicks = MaceShieldBreakHandler.computeShieldBreakTicks(defender, (LivingEntity) direct, config);
            if (breakTicks > 0) {
                // Deferred: vanilla must still block this hit with the shield before it drops.
                queueShieldDisable(defender, breakTicks, FeedbackKind.MACE_SHIELD_BROKEN);
                CombatSounds.playMaceShieldBreak(defender);
            }
        }

        // 3) Everything else is an ordinary shield block, handled by vanilla.
        if (defender.blockedByShield(source)) {
            state.noteEffectiveBlock();
        }

        // Optional partial damage for ordinary projectile blocks when the reduction is below 100%.
        if (direct instanceof PersistentProjectileEntity && config.normalBlockDamageReduction < 1.0
                && amount > 0.0F && Float.isFinite(amount) && defender.blockedByShield(source)) {
            float residual = (float) (amount * (1.0 - config.normalBlockDamageReduction));
            if (residual > 0.0F && Float.isFinite(residual)) {
                applyResidualProjectileDamage(defender, source, residual);
            }
        }

        return true;
    }

    /** Allowed parry window for a participant: the dummy scales the window, players get ping tolerance. */
    public static int allowedWindowTicks(LivingEntity defender, ParryConfig config) {
        if (defender instanceof ParryDummyEntity dummy) {
            return dummy.getDifficulty().adjustWindow(config.parryWindowTicks);
        }
        int ping = 0;
        if (defender instanceof ServerPlayerEntity player) {
            ping = Math.max(0, player.networkHandler.getLatency());
        }
        return ParryRules.playerAllowedWindow(config.parryWindowTicks, ping, config.pingToleranceTicks);
    }

    private static boolean isDirectMelee(DamageSource source, LivingEntity defender) {
        Entity direct = source.getSource();
        return direct instanceof LivingEntity attacker && attacker != defender && source.getAttacker() == attacker;
    }

    /**
     * Applies the unblocked part of a normally blocked projectile as real damage. The nested damage
     * call bypasses our own listener and vanilla's shield check for this thread only.
     */
    private static void applyResidualProjectileDamage(LivingEntity defender, DamageSource source, float residual) {
        ResidualDamageGuard.setBypassing(true);
        try {
            defender.damage(source, residual);
        } finally {
            ResidualDamageGuard.setBypassing(false);
        }
    }
}

package com.foxenstudio.perfectparry.dummy;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.config.ParryConfigManager;
import com.foxenstudio.perfectparry.parry.ParryService;
import com.foxenstudio.perfectparry.projectile.ProjectileReflection;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Server-side combat brain of the testing dummy.
 *
 * <p>Shield parrying works exactly like for a player: the brain only decides when to raise and
 * lower the shield and whether to swing at the target; a hit is resolved by the shared
 * {@link ParryService}.</p>
 *
 * <p>Shield behaviour (defensive, balanced and defensive training): the guard goes up when a player
 * within melee range is looking at the dummy, or when an arrow will arrive within the dummy's
 * difficulty-scaled parry window. The guard lowers after {@link ParryDummyEntity#SHIELD_LOWER_DELAY_TICKS}
 * ticks without a threat.</p>
 *
 * <p>Attack behaviour: aggressive, balanced and training modes chase the target and swing with the
 * configured cooldown. Training swings are fully animated but deal no damage.</p>
 */
public final class DummyParryBrain {
    /** Slightly above the vanilla 3.0 block melee reach so the guard goes up just before a hit is possible. */
    private static final double MELEE_DETECTION_RANGE = 3.4;
    private static final double MELEE_LOOK_DOT = 0.8;
    private static final double ARROW_SCAN_RANGE = 16.0;
    private static final double ARROW_AIM_DOT = 0.985;
    /** Distance at which the dummy stops walking toward its target before attacking. */
    private static final double APPROACH_DISTANCE = 2.6;
    private static final double CHASE_SPEED = 1.0;
    private static final double DEFENSIVE_SPEED = 0.8;

    private DummyParryBrain() {
    }

    public static void tick(ParryDummyEntity dummy, ServerWorld world) {
        ParryConfig config = ParryConfigManager.get();
        DummyMode mode = dummy.getMode();
        PlayerEntity target = dummy.resolveTarget(world, config.dummyAggroRange);

        if (target != null) {
            face(dummy, target);
        }

        boolean shieldAllowed = mode == DummyMode.DEFENSIVE
                || mode == DummyMode.BALANCED
                || (mode == DummyMode.TRAINING && !dummy.isTrainingAggressive());
        boolean shieldUsable = shieldAllowed && !dummy.isShieldDisabled();
        int window = dummy.getDifficulty().adjustWindow(config.parryWindowTicks);

        boolean threat = shieldUsable && (isMeleeThreat(dummy, world) || isArrowIncoming(dummy, world, window));
        if (threat) {
            dummy.setShieldIdleTicks(0);
            if (!dummy.isGuardRaised()) {
                dummy.startShieldGuard();
            }
        } else if (dummy.isGuardRaised()) {
            dummy.setShieldIdleTicks(dummy.getShieldIdleTicks() + 1);
            if (!shieldAllowed || dummy.getShieldIdleTicks() >= ParryDummyEntity.SHIELD_LOWER_DELAY_TICKS) {
                dummy.stopShieldGuard();
            }
        }

        boolean combatActive = config.dummyAiEnabled && target != null && mode != DummyMode.PASSIVE;
        if (!combatActive) {
            dummy.getNavigation().stop();
        } else {
            double distance = dummy.distanceTo(target);
            boolean attacks = mode == DummyMode.AGGRESSIVE || mode == DummyMode.BALANCED
                    || mode == DummyMode.TRAINING;
            if (attacks) {
                if (distance > APPROACH_DISTANCE) {
                    dummy.getNavigation().startMovingTo(target, CHASE_SPEED);
                } else {
                    dummy.getNavigation().stop();
                }
                if (dummy.canReach(target) && dummy.getAttackCooldown() <= 0) {
                    dummy.performAttack(target, config, mode == DummyMode.TRAINING);
                }
            } else {
                // Defensive: keep some distance but stay close enough to be attacked.
                if (distance > 4.0) {
                    dummy.getNavigation().startMovingTo(target, DEFENSIVE_SPEED);
                } else {
                    dummy.getNavigation().stop();
                }
            }
        }

        // Track the dummy's shield state exactly like the server tick does for players.
        ParryService.syncShieldState(dummy, world.getTime());
    }

    private static void face(ParryDummyEntity dummy, PlayerEntity player) {
        double dx = player.getX() - dummy.getX();
        double dz = player.getZ() - dummy.getZ();
        if (dx * dx + dz * dz < 1.0E-4) {
            return;
        }
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        dummy.setYaw(yaw);
        dummy.setHeadYaw(yaw);
        dummy.setBodyYaw(yaw);
    }

    private static boolean isMeleeThreat(ParryDummyEntity dummy, ServerWorld world) {
        Vec3d center = dummy.getBoundingBox().getCenter();
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class,
                dummy.getBoundingBox().expand(MELEE_DETECTION_RANGE), p -> p.isAlive() && !p.isSpectator())) {
            Vec3d toDummy = center.subtract(player.getEyePos());
            double distance = toDummy.length();
            if (distance > MELEE_DETECTION_RANGE || distance < 1.0E-3) {
                continue;
            }
            Vec3d look = player.getRotationVector();
            if (look.dotProduct(toDummy.multiply(1.0 / distance)) >= MELEE_LOOK_DOT) {
                return true;
            }
        }
        return false;
    }

    private static boolean isArrowIncoming(ParryDummyEntity dummy, ServerWorld world, int window) {
        Vec3d center = dummy.getBoundingBox().getCenter();
        Box scan = dummy.getBoundingBox().expand(ARROW_SCAN_RANGE);
        for (PersistentProjectileEntity projectile : world.getEntitiesByClass(PersistentProjectileEntity.class,
                scan, p -> p.isAlive() && p.getOwner() != dummy)) {
            if (!ProjectileReflection.isReflectableArrow(projectile)) {
                continue;
            }
            Vec3d velocity = projectile.getVelocity();
            double speed = velocity.length();
            if (speed < 0.05) {
                continue;
            }
            Vec3d toDummy = center.subtract(projectile.getPos());
            double distance = toDummy.length();
            if (distance < 1.0E-3 || distance > ARROW_SCAN_RANGE) {
                continue;
            }
            double cosine = velocity.dotProduct(toDummy) / (speed * distance);
            if (cosine < ARROW_AIM_DOT) {
                continue;
            }
            double ticksToImpact = distance / speed;
            if (ticksToImpact <= window + 0.5) {
                return true;
            }
        }
        return false;
    }
}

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
 * Server-side "brain" of the testing dummy.
 *
 * <p>It has no learning and no randomness. It raises its vanilla shield when it detects a threat:</p>
 * <ul>
 *     <li>Melee: a player within reach who is looking at the dummy. The guard goes up when the player
 *     is about to be able to hit, so the parry window starts at that moment.</li>
 *     <li>Projectile: an arrow flying directly at the dummy that will arrive within the dummy's
 *     difficulty-scaled parry window.</li>
 * </ul>
 * <p>The guard is lowered after {@link ParryDummyEntity#SHIELD_LOWER_DELAY_TICKS} ticks without a
 * threat. Looking away for a moment therefore resets the guard and starts a fresh parry window.</p>
 *
 * <p>The brain only decides when to raise or lower the shield. Whether a hit is a Perfect Parry or an
 * ordinary block is decided by the shared {@link com.foxenstudio.perfectparry.parry.ParryService},
 * exactly like for a player.</p>
 */
public final class DummyParryBrain {
    /** Slightly above the vanilla 3.0 block melee reach so the guard goes up just before a hit is possible. */
    private static final double MELEE_DETECTION_RANGE = 3.4;
    private static final double MELEE_LOOK_DOT = 0.8;
    private static final double ARROW_SCAN_RANGE = 16.0;
    private static final double ARROW_AIM_DOT = 0.985;
    private static final double FACE_RANGE = 16.0;

    private DummyParryBrain() {
    }

    public static void tick(ParryDummyEntity dummy, ServerWorld world) {
        ParryConfig config = ParryConfigManager.get();
        int window = dummy.getDifficulty().adjustWindow(config.parryWindowTicks);

        PlayerEntity nearest = findNearestPlayer(dummy, world);
        if (nearest != null) {
            face(dummy, nearest);
        }

        boolean threat = isMeleeThreat(dummy, world) || isArrowIncoming(dummy, world, window);

        if (threat) {
            dummy.setShieldIdleTicks(0);
            if (!dummy.isGuardRaised()) {
                dummy.startShieldGuard();
            }
        } else if (dummy.isGuardRaised()) {
            dummy.setShieldIdleTicks(dummy.getShieldIdleTicks() + 1);
            if (dummy.getShieldIdleTicks() >= ParryDummyEntity.SHIELD_LOWER_DELAY_TICKS) {
                dummy.stopShieldGuard();
            }
        }

        // Track the dummy's shield state exactly like the server tick does for players.
        ParryService.syncShieldState(dummy, world.getTime());
    }

    private static PlayerEntity findNearestPlayer(ParryDummyEntity dummy, ServerWorld world) {
        PlayerEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class,
                dummy.getBoundingBox().expand(FACE_RANGE), p -> p.isAlive() && !p.isSpectator())) {
            double distance = player.squaredDistanceTo(dummy);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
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

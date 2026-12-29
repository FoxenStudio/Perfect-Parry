package com.foxenstudio.perfectparry.projectile;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.config.ParryConfigManager;
import com.foxenstudio.perfectparry.parry.ParryRules;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.SpectralArrowEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Server-side arrow reflection for Perfect Parries.
 *
 * <p>Flow: while the arrow hits the parrying entity, the damage call is cancelled inside
 * {@code PersistentProjectileEntity#onEntityHit} and a reflection request is armed on the arrow.
 * Vanilla then applies its ordinary 20% "bounce" velocity; at the end of {@code onEntityHit} the
 * armed request is completed here, which overwrites the velocity with the real reflection. This
 * keeps the projectile entity itself (no duplication) and makes the reflection the final result.</p>
 */
public final class ProjectileReflection {
    /** Arrow gravity is 0.05 blocks/tick^2; half of that is used to compensate the drop. */
    private static final double GRAVITY_COMPENSATION = 0.025;
    private static final double MAX_GRAVITY_COMPENSATION = 2.5;

    private ProjectileReflection() {
    }

    /** Only arrows can be reflected. Tridents and other projectiles keep vanilla shield behavior. */
    public static boolean isReflectableArrow(Entity entity) {
        return entity instanceof ArrowEntity || entity instanceof SpectralArrowEntity;
    }

    /**
     * Arms a reflection for the given arrow. The actual velocity change happens at the end of the
     * vanilla hit handling (see {@link #completeReflection(PersistentProjectileEntity)}).
     *
     * @return {@code true} when the reflection was armed
     */
    public static boolean armReflection(PersistentProjectileEntity projectile, LivingEntity defender, ParryConfig config) {
        if (!isReflectableArrow(projectile) || !projectile.isAlive() || projectile.getWorld().isClient) {
            return false;
        }
        if (!(projectile instanceof ParryProjectileData data) || data.isReflectionPending()) {
            return false;
        }
        // Capture the incoming speed before vanilla modifies the velocity in its blocked branch.
        double originalSpeed = projectile.getVelocity().length();
        data.armReflection(defender, originalSpeed);
        return true;
    }

    /** Completes an armed reflection. Called at the end of {@code PersistentProjectileEntity#onEntityHit}. */
    public static void completeReflection(PersistentProjectileEntity projectile) {
        if (!(projectile instanceof ParryProjectileData data) || !data.isReflectionPending()) {
            return;
        }
        LivingEntity defender = data.getPendingDefender();
        double originalSpeed = data.getPendingSpeed();
        data.clearPendingReflection();

        if (!(projectile.getWorld() instanceof ServerWorld) || defender == null || !defender.isAlive()) {
            return;
        }

        ParryConfig config = ParryConfigManager.get();
        // The arrow keeps its original speed with the default multiplier (1.0). The Perfect Parry
        // bonus is added to damage later (see PersistentProjectileEntityMixin), never to speed.
        double newSpeed = ParryRules.reflectedArrowSpeed(originalSpeed, config.projectileSpeedMultiplier);

        Vec3d releasePos = defender.getPos().add(0.0, defender.getHeight() * 0.75, 0.0);
        Entity originalShooter = projectile.getOwner();

        Vec3d direction = null;
        if (originalShooter instanceof LivingEntity shooter && shooter != defender && shooter.isAlive()) {
            Vec3d target = shooter.getPos().add(0.0, shooter.getHeight() * 0.5, 0.0);
            Vec3d delta = target.subtract(releasePos);
            double distance = delta.length();
            if (distance > 1.0E-4) {
                double travelTicks = distance / newSpeed;
                double lift = Math.min(MAX_GRAVITY_COMPENSATION, GRAVITY_COMPENSATION * travelTicks * travelTicks);
                direction = delta.add(0.0, lift, 0.0).normalize();
            }
        }
        if (direction == null) {
            // No valid shooter: send the arrow back along its incoming path.
            Vec3d incoming = projectile.getVelocity();
            if (incoming.lengthSquared() < 1.0E-8) {
                incoming = defender.getRotationVector();
            }
            if (incoming.lengthSquared() < 1.0E-8) {
                return;
            }
            direction = incoming.normalize();
        }

        Vec3d newVelocity = direction.multiply(newSpeed);
        Vec3d spawnPos = releasePos.add(direction.multiply(0.6));

        projectile.setPosition(spawnPos.x, spawnPos.y, spawnPos.z);
        projectile.setVelocity(newVelocity);
        projectile.velocityDirty = true;
        projectile.velocityModified = true;

        // Ownership moves to the parrier so the reflected arrow can damage the original shooter and
        // can be parried back again. The projectile entity itself is preserved (no duplication).
        projectile.setOwner(defender);

        double updatedBonus = ParryRules.accumulateArrowBonus(data.getAccumulatedArrowBonus(),
                config.arrowDamageBonus, config.maxArrowBonus);
        data.setAccumulatedArrowBonus(updatedBonus);
    }
}

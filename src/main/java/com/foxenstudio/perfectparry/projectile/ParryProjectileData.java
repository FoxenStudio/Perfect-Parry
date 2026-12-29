package com.foxenstudio.perfectparry.projectile;

import net.minecraft.entity.LivingEntity;

/**
 * Duck interface implemented by {@code PersistentProjectileEntityMixin}. It stores the accumulated
 * Perfect Parry arrow bonus on the projectile itself (persisted in NBT) and a one-shot pending
 * reflection request.
 */
public interface ParryProjectileData {
    double getAccumulatedArrowBonus();

    void setAccumulatedArrowBonus(double bonus);

    boolean isReflectionPending();

    LivingEntity getPendingDefender();

    double getPendingSpeed();

    void armReflection(LivingEntity defender, double originalSpeed);

    void clearPendingReflection();
}

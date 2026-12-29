package com.foxenstudio.perfectparry.mixin;

import com.foxenstudio.perfectparry.projectile.ParryProjectileData;
import com.foxenstudio.perfectparry.projectile.ProjectileReflection;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.hit.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds Perfect Parry data to every persistent projectile (arrows, spectral arrows, tridents).
 *
 * <p>Purpose of each injection:</p>
 * <ul>
 *     <li>Stores the accumulated arrow damage bonus on the projectile and persists it in NBT, so
 *     the bonus survives chunk saves and cannot be stacked by duplicating items.</li>
 *     <li>{@code onEntityHit} argument modifier: adds the accumulated bonus to the final arrow
 *     damage (flat bonus, independent of arrow speed).</li>
 *     <li>{@code onEntityHit} return hook: completes an armed reflection after vanilla's blocked
 *     branch, so the reflected velocity and ownership are the final result of the hit.</li>
 * </ul>
 */
@Mixin(PersistentProjectileEntity.class)
public abstract class PersistentProjectileEntityMixin implements ParryProjectileData {
    private static final String NBT_ARROW_BONUS = "PerfectParryArrowBonus";

    @Unique
    private double perfectParry$accumulatedArrowBonus = 0.0;
    @Unique
    private boolean perfectParry$reflectionPending = false;
    @Unique
    @Nullable
    private LivingEntity perfectParry$pendingDefender = null;
    @Unique
    private double perfectParry$pendingSpeed = 0.0;

    @Override
    public double getAccumulatedArrowBonus() {
        return this.perfectParry$accumulatedArrowBonus;
    }

    @Override
    public void setAccumulatedArrowBonus(double bonus) {
        this.perfectParry$accumulatedArrowBonus = Math.max(0.0, bonus);
    }

    @Override
    public boolean isReflectionPending() {
        return this.perfectParry$reflectionPending;
    }

    @Override
    @Nullable
    public LivingEntity getPendingDefender() {
        return this.perfectParry$pendingDefender;
    }

    @Override
    public double getPendingSpeed() {
        return this.perfectParry$pendingSpeed;
    }

    @Override
    public void armReflection(LivingEntity defender, double originalSpeed) {
        this.perfectParry$reflectionPending = true;
        this.perfectParry$pendingDefender = defender;
        this.perfectParry$pendingSpeed = originalSpeed;
    }

    @Override
    public void clearPendingReflection() {
        this.perfectParry$reflectionPending = false;
        this.perfectParry$pendingDefender = null;
        this.perfectParry$pendingSpeed = 0.0;
    }

    /** Persists the accumulated Perfect Parry bonus with the projectile entity. */
    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void perfectParry$writeBonus(NbtCompound nbt, CallbackInfo ci) {
        if (this.perfectParry$accumulatedArrowBonus > 0.0) {
            nbt.putDouble(NBT_ARROW_BONUS, this.perfectParry$accumulatedArrowBonus);
        }
    }

    /** Restores the accumulated Perfect Parry bonus from NBT. */
    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void perfectParry$readBonus(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains(NBT_ARROW_BONUS, NbtElement.NUMBER_TYPE)) {
            this.perfectParry$accumulatedArrowBonus = Math.max(0.0, nbt.getDouble(NBT_ARROW_BONUS));
        }
    }

    /**
     * Adds the accumulated Perfect Parry bonus to the damage passed to {@code entity.damage(...)}
     * inside {@code onEntityHit}. The bonus is flat and does not depend on the arrow's speed.
     */
    @ModifyArg(method = "onEntityHit",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"),
            index = 1)
    private float perfectParry$addArrowBonus(float amount) {
        if (this.perfectParry$accumulatedArrowBonus <= 0.0) {
            return amount;
        }
        return amount + (float) this.perfectParry$accumulatedArrowBonus;
    }

    /**
     * Completes an armed reflection at the end of {@code onEntityHit} (after vanilla's blocked
     * branch applied its 20% bounce), so the reflected velocity, position and ownership win.
     */
    @Inject(method = "onEntityHit", at = @At("RETURN"))
    private void perfectParry$finishReflection(EntityHitResult entityHitResult, CallbackInfo ci) {
        if (this.perfectParry$reflectionPending) {
            ProjectileReflection.completeReflection((PersistentProjectileEntity) (Object) this);
        }
    }
}

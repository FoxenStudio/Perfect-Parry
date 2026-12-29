package com.foxenstudio.perfectparry.mixin;

import com.foxenstudio.perfectparry.parry.ResidualDamageGuard;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets the residual part of an ordinary projectile block through the vanilla shield check.
 *
 * <p>This only has an effect inside {@link com.foxenstudio.perfectparry.parry.ParryService}'s
 * guarded nested damage call (when "normal block damage reduction" is configured below 100%).
 * Outside of that call the guard is inactive and vanilla shield behavior is unchanged.</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "blockedByShield", at = @At("HEAD"), cancellable = true)
    private void perfectParry$bypassShieldForResidualDamage(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (ResidualDamageGuard.isBypassing()) {
            cir.setReturnValue(false);
        }
    }
}

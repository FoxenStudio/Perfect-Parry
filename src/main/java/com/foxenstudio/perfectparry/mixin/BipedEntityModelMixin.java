package com.foxenstudio.perfectparry.mixin;

import com.foxenstudio.perfectparry.stun.ClientStunState;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin<T extends LivingEntity> {

    @Inject(method = "setAngles", at = @At("TAIL"))
    private void perfectParry$shakeStunnedHead(T entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player)) {
            return;
        }
        if (!ClientStunState.isStunned(player.getUuid())) {
            return;
        }
        long now = ClientStunState.worldTicks();
        float yawOffset = MathHelper.sin(now * 1.6F) * 0.4F;
        float pitchOffset = MathHelper.cos(now * 2.1F) * 0.2F;
        float rollOffset = MathHelper.sin(now * 1.3F) * 0.25F;
        ((BipedEntityModel<?>) (Object) this).head.yaw += yawOffset;
        ((BipedEntityModel<?>) (Object) this).head.pitch += pitchOffset;
        ((BipedEntityModel<?>) (Object) this).head.roll += rollOffset;
    }
}
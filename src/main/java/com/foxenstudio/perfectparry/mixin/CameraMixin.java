package com.foxenstudio.perfectparry.mixin;

import com.foxenstudio.perfectparry.stun.ClientStunState;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private float yaw;

    @Shadow
    private float pitch;

    @Inject(method = "update", at = @At("TAIL"))
    private void perfectParry$shakeCamera(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (!(focusedEntity instanceof PlayerEntity player)) {
            return;
        }
        if (!ClientStunState.isStunned(player.getUuid())) {
            return;
        }
        long now = ClientStunState.worldTicks();
        this.yaw += MathHelper.sin(now * 1.6F) * 4.0F;
        this.pitch += MathHelper.cos(now * 2.1F) * 2.0F;
    }
}
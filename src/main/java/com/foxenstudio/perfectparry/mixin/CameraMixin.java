package com.foxenstudio.perfectparry.mixin;

import com.foxenstudio.perfectparry.stun.StunManager;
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

    /**
     * While the focused player has the Stunned effect, add a small shake offset to the camera angles
     * for this frame only. Nothing is stored, so the view returns to normal by itself as soon as
     * the effect ends.
     */
    @Inject(method = "update", at = @At("TAIL"))
    private void perfectParry$shakeCamera(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (!(focusedEntity instanceof PlayerEntity player)) {
            return;
        }
        if (!StunManager.isStunned(player)) {
            return;
        }
        float time = player.age + tickDelta;
        float offsetYaw = MathHelper.sin(time * 1.6F) * 4.0F;
        float offsetPitch = MathHelper.cos(time * 2.1F) * 2.0F;
        this.yaw += offsetYaw;
        this.pitch = MathHelper.clamp(this.pitch + offsetPitch, -90.0F, 90.0F);
    }
}

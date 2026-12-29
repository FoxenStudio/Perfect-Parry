package com.foxenstudio.perfectparry.mixin;

import com.foxenstudio.perfectparry.stun.ClientStunState;
import com.foxenstudio.perfectparry.stun.StunManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    private boolean perfectParry$isStunned() {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self.getWorld().isClient()) {
            return ClientStunState.isStunned(self.getUuid());
        }
        return StunManager.isStunned(self, self.getWorld().getTime());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void perfectParry$zeroHorizontalVelocityWhenStunned(CallbackInfo ci) {
        if (perfectParry$isStunned()) {
            PlayerEntity self = (PlayerEntity) (Object) this;
            self.setVelocity(0.0, self.getVelocity().y, 0.0);
            self.velocityDirty = true;
        }
    }
}
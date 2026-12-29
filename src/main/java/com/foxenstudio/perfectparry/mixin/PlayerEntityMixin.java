package com.foxenstudio.perfectparry.mixin;

import com.foxenstudio.perfectparry.stun.StunManager;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Movement and item-use restrictions while a player has the Stunned effect. */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void perfectParry$rootWhenStunned(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (!StunManager.isStunned(self)) {
            return;
        }
        // Root the player horizontally, keep gravity, and drop any shield/item that is being used.
        self.setVelocity(0.0, self.getVelocity().y, 0.0);
        self.velocityDirty = true;
        if (self.isUsingItem()) {
            self.stopUsingItem();
        }
    }

    @Inject(method = "jump", at = @At("HEAD"), cancellable = true)
    private void perfectParry$noJumpWhenStunned(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (StunManager.isStunned(self)) {
            ci.cancel();
        }
    }
}

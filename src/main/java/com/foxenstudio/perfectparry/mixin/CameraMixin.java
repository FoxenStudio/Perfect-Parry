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

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private float yaw;

    @Shadow
    private float pitch;

    private static final Map<UUID, float[]> BASE = new IdentityHashMap<>();

    @Inject(method = "update", at = @At("TAIL"))
    private void perfectParry$shakeCamera(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (!(focusedEntity instanceof PlayerEntity player)) {
            return;
        }
        UUID uuid = player.getUuid();
        float[] base = BASE.get(uuid);
        if (base == null) {
            base = new float[]{this.yaw, this.pitch};
            BASE.put(uuid, base);
        }
        if (!ClientStunState.isStunned(uuid)) {
            this.yaw = base[0];
            this.pitch = base[1];
            return;
        }
        long now = ClientStunState.worldTicks();
        float offsetYaw = MathHelper.sin(now * 1.6F) * 4.0F;
        float offsetPitch = MathHelper.cos(now * 2.1F) * 2.0F;
        this.yaw = base[0] + offsetYaw;
        this.pitch = base[1] + offsetPitch;
    }
}
package com.foxenstudio.perfectparry.util;

import com.foxenstudio.perfectparry.dummy.ParryDummyEntity;
import com.foxenstudio.perfectparry.network.FeedbackKind;
import com.foxenstudio.perfectparry.network.ModNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Vec3d;

/** Helpers around vanilla shield use. */
public final class ShieldUtils {
    private ShieldUtils() {
    }

    /**
     * {@code true} while the entity is actively using a shield. This starts on the first tick the
     * shield is raised and therefore includes the vanilla 5-tick shield raise warm-up.
     */
    public static boolean isUsingShield(LivingEntity entity) {
        if (!entity.isUsingItem()) {
            return false;
        }
        ItemStack stack = entity.getActiveItem();
        return !stack.isEmpty() && stack.getItem() instanceof ShieldItem && stack.getUseAction() == UseAction.BLOCK;
    }

    /**
     * Same horizontal facing rule vanilla uses for shield blocks: the damage source must be in the
     * half-space in front of the defender's head yaw.
     */
    public static boolean isSourceInFront(LivingEntity defender, DamageSource source) {
        Vec3d sourcePos = source.getPosition();
        if (sourcePos == null) {
            return false;
        }
        Vec3d look = defender.getRotationVector(0.0F, defender.getHeadYaw());
        // Vector from the defender to the damage source (horizontal only).
        Vec3d toSource = defender.getPos().relativize(sourcePos);
        toSource = new Vec3d(toSource.x, 0.0, toSource.z);
        if (toSource.lengthSquared() < 1.0E-7) {
            // Source is directly above or underneath: treat as in front.
            return true;
        }
        Vec3d flatLook = new Vec3d(look.x, 0.0, look.z);
        if (flatLook.lengthSquared() < 1.0E-7) {
            return false;
        }
        return toSource.normalize().dotProduct(flatLook.normalize()) > 0.0;
    }

    /** {@return the shield stack the entity is actively blocking with, or an empty stack} */
    public static ItemStack getActiveShield(LivingEntity entity) {
        if (!isUsingShield(entity)) {
            return ItemStack.EMPTY;
        }
        return entity.getActiveItem();
    }

    /**
     * Disables the shield of an entity for {@code ticks} as a Perfect Parry result. Players get the
     * same shield item cooldown vanilla uses for an axe disable, and the raised shield is lowered.
     */
    public static void disableShield(LivingEntity entity, int ticks) {
        disableShield(entity, ticks, FeedbackKind.SHIELD_DISABLED);
    }

    /**
     * Disables the shield of an entity for {@code ticks} and reports it with the given feedback kind.
     */
    public static void disableShield(LivingEntity entity, int ticks, FeedbackKind feedbackKind) {
        if (entity == null || ticks <= 0) {
            return;
        }
        if (entity instanceof ServerPlayerEntity player) {
            player.getItemCooldownManager().set(Items.SHIELD, ticks);
            player.clearActiveItem();
            if (feedbackKind != null) {
                ModNetworking.sendFeedback(player, feedbackKind, ticks);
            }
        } else if (entity instanceof ParryDummyEntity dummy) {
            dummy.disableShield(ticks);
            dummy.clearActiveItem();
        }
    }
}

package com.foxenstudio.perfectparry.network;

import com.foxenstudio.perfectparry.config.ClientPreferences;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.Locale;

/** Client-side presentation of server-confirmed combat results. Purely cosmetic. */
public final class ClientFeedbackHandler {
    private ClientFeedbackHandler() {
    }

    public static void handle(ParryFeedbackPayload payload) {
        if (!ClientPreferences.get().showActionBarFeedback) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.inGameHud == null) {
            return;
        }
        FeedbackKind kind = FeedbackKind.fromId(payload.kind());
        if (kind == null) {
            return;
        }

        if (kind == FeedbackKind.ATTACK_STUNNED) {
            // Stun is shown visually (head shake), not as text.
            return;
        }
        Text message = switch (kind) {
            case PERFECT_PARRY -> Text.translatable("message.perfect_parry.perfect_parry");
            case PERFECT_PARRY_PROJECTILE -> Text.translatable("message.perfect_parry.perfect_parry_projectile");
            case PERFECT_PARRY_MACE -> Text.translatable("message.perfect_parry.perfect_parry_mace");
            case MACE_BOUNCED -> Text.translatable("message.perfect_parry.mace_bounced", seconds(payload.value()));
            case SHIELD_PENALTY -> Text.translatable("message.perfect_parry.shield_penalty", seconds(payload.value()));
            case SHIELD_DISABLED -> Text.translatable("message.perfect_parry.shield_disabled", seconds(payload.value()));
            case MACE_SHIELD_BROKEN -> Text.translatable("message.perfect_parry.mace_shield_broken", seconds(payload.value()));
            case ATTACK_STUNNED -> null;
        };
        client.inGameHud.setOverlayMessage(message, false);
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / 20.0);
    }
}

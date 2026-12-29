package com.foxenstudio.perfectparry;

import com.foxenstudio.perfectparry.command.PerfectParryCommands;
import com.foxenstudio.perfectparry.config.ParryConfigManager;
import com.foxenstudio.perfectparry.dummy.ModEntities;
import com.foxenstudio.perfectparry.effect.ModStatusEffects;
import com.foxenstudio.perfectparry.network.ModNetworking;
import com.foxenstudio.perfectparry.parry.ParryService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint of Perfect Parry. All gameplay decisions live on the server. */
public class PerfectParryMod implements ModInitializer {
    public static final String MOD_ID = "perfect_parry";
    public static final Logger LOGGER = LoggerFactory.getLogger("Perfect Parry");

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModEntities.register();
        ModStatusEffects.register();
        ModNetworking.registerCommon();
        PerfectParryCommands.register();

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            ParryConfigManager.load();
            ModNetworking.onServerStarting(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ModNetworking.syncConfigToAll());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ModNetworking.onServerStopped(server);
            ParryService.onServerStopped();
        });

        ServerTickEvents.END_SERVER_TICK.register(ParryService::onServerTick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(ParryService::onAllowDamage);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ParryService.onPlayerJoin(handler.getPlayer());
            ModNetworking.sendConfig(handler.getPlayer());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ParryService.onPlayerLeave(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> ParryService.onPlayerRespawn(newPlayer));

        // A stunned player cannot attack or interact with items, blocks, entities or shields.
        AttackEntityCallback.EVENT.register(ParryService::onAttackEntity);
        UseItemCallback.EVENT.register(ParryService::onUseItem);
        UseBlockCallback.EVENT.register(ParryService::onUseBlock);
        UseEntityCallback.EVENT.register(ParryService::onUseEntity);
        PlayerBlockBreakEvents.BEFORE.register(ParryService::onBlockBreak);
    }
}

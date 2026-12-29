package com.foxenstudio.perfectparry;

import com.foxenstudio.perfectparry.config.ClientPreferences;
import com.foxenstudio.perfectparry.dummy.ModEntities;
import com.foxenstudio.perfectparry.dummy.ParryDummyEntityRenderer;
import com.foxenstudio.perfectparry.network.ModNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client entrypoint: local presentation preferences and payload receivers. */
public class PerfectParryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPreferences.load();
        ModNetworking.registerClient();
        EntityRendererRegistry.register(ModEntities.PARRY_DUMMY, ParryDummyEntityRenderer::new);
    }
}

package com.foxenstudio.perfectparry;

import com.foxenstudio.perfectparry.config.ClientPreferences;
import com.foxenstudio.perfectparry.network.ModNetworking;
import net.fabricmc.api.ClientModInitializer;

/** Client entrypoint: local presentation preferences and payload receivers. */
public class PerfectParryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPreferences.load();
        ModNetworking.registerClient();
    }
}

package com.foxenstudio.perfectparry.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Mod Menu integration. The configuration button is only offered when Cloth Config is installed.
 * In singleplayer the menu edits the integrated server's configuration; on a multiplayer server it
 * shows the synchronized server configuration read-only.
 */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("cloth-config")) {
            return null;
        }
        return ConfigScreens::create;
    }
}

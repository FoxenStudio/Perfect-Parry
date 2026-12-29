package com.foxenstudio.perfectparry.config;

import com.foxenstudio.perfectparry.PerfectParryMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Local presentation preferences of this client. These never affect gameplay rules and are kept
 * separate from the server-owned {@link ParryConfig}.
 */
public final class ClientPreferences {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FILE_NAME = "perfect_parry-client.json";
    private static ClientPreferences instance = new ClientPreferences();

    /** Show Perfect Parry / stun messages on the action bar. */
    public boolean showActionBarFeedback = true;

    public static ClientPreferences get() {
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static void load() {
        Path path = path();
        if (Files.exists(path)) {
            try {
                ClientPreferences loaded = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), ClientPreferences.class);
                if (loaded != null) {
                    instance = loaded;
                    return;
                }
            } catch (IOException | RuntimeException e) {
                PerfectParryMod.LOGGER.warn("Could not read client preferences: {}", e.getMessage());
            }
        }
        save();
    }

    public static void save() {
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException e) {
            PerfectParryMod.LOGGER.warn("Could not save client preferences: {}", e.getMessage());
        }
    }
}

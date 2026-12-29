package com.foxenstudio.perfectparry.config;

import com.foxenstudio.perfectparry.PerfectParryMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Owns the authoritative server gameplay configuration ({@code config/perfect_parry.json}).
 *
 * <p>In singleplayer the integrated server owns this file, so the world owner controls gameplay
 * settings. On a dedicated server the server administrator owns it. Clients only receive a synced
 * copy and can never change these values.</p>
 */
public final class ParryConfigManager {
    private static final String FILE_NAME = "perfect_parry.json";
    private static final List<Runnable> CHANGE_LISTENERS = new ArrayList<>();
    private static ParryConfig config = new ParryConfig();

    private ParryConfigManager() {
    }

    public static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    /** The current authoritative gameplay configuration. */
    public static ParryConfig get() {
        return config;
    }

    /** Registers a listener that is notified after the configuration was reloaded or changed. */
    public static void addChangeListener(Runnable listener) {
        CHANGE_LISTENERS.add(listener);
    }

    /**
     * Loads the configuration from disk. Creates the file with defaults when missing. When the
     * file cannot be parsed, it is backed up and defaults are used.
     */
    public static void load() {
        Path path = getConfigPath();
        ParryConfig loaded = null;

        if (Files.exists(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                loaded = ParryConfig.fromJson(json);
                if (loaded == null) {
                    Path backup = path.resolveSibling(FILE_NAME + ".invalid");
                    Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
                    PerfectParryMod.LOGGER.warn("Invalid Perfect Parry config. Backup saved to {}. Using defaults.", backup);
                }
            } catch (IOException e) {
                PerfectParryMod.LOGGER.warn("Could not read Perfect Parry config: {}", e.getMessage());
            }
        }

        if (loaded == null) {
            loaded = ParryConfig.defaults();
        }

        boolean changed = loaded.validate();
        config = loaded;

        if (changed || !Files.exists(path)) {
            save();
        }
    }

    /** Saves the current configuration to disk. */
    public static void save() {
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, config.toJson(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            PerfectParryMod.LOGGER.error("Could not save Perfect Parry config: {}", e.getMessage());
        }
    }

    /** Re-reads the file from disk and notifies listeners (used by {@code /pp config reload}). */
    public static void reload() {
        load();
        notifyListeners();
    }

    /**
     * Validates, stores, saves and publishes a new configuration (used by the in-game menu).
     *
     * @return {@code true} when the configuration was accepted
     */
    public static boolean apply(ParryConfig newConfig) {
        if (newConfig == null) {
            return false;
        }
        newConfig.validate();
        config = newConfig;
        save();
        notifyListeners();
        return true;
    }

    private static void notifyListeners() {
        for (Runnable listener : CHANGE_LISTENERS) {
            try {
                listener.run();
            } catch (RuntimeException e) {
                PerfectParryMod.LOGGER.warn("Config change listener failed: {}", e.getMessage());
            }
        }
    }
}

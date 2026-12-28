package com.supernuker.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("supernuker");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve("supernuker");
    private static final Path FILE = DIRECTORY.resolve("config.json");

    private static NukerConfig config = new NukerConfig();

    private ConfigManager() {
    }

    public static NukerConfig get() {
        return config;
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        try {
            NukerConfig loaded = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), NukerConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                config = loaded;
            }
        } catch (IOException | JsonParseException exception) {
            LOGGER.error("Failed to load {}", FILE, exception);
            backup();
        }
    }

    public static boolean save() {
        try {
            Files.createDirectories(DIRECTORY);
            Files.writeString(FILE, GSON.toJson(config), StandardCharsets.UTF_8);
            return true;
        } catch (IOException exception) {
            LOGGER.error("Failed to save {}", FILE, exception);
            return false;
        }
    }

    private static void backup() {
        try {
            Files.copy(FILE, DIRECTORY.resolve("config.json.bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            LOGGER.error("Failed to back up {}", FILE, exception);
        }
    }
}
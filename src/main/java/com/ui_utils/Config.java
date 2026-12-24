package com.ui_utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Settings kept between two launches, in config/ui_utils.json.
 */
public class Config {
    private static final Logger LOGGER = LoggerFactory.getLogger("ui-utils");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public String commandPrefix = ",";
    public boolean enabled = true;

    /**
     * @return The saved settings, or the default ones if the file is missing or damaged
     */
    public static Config load(Path file) {
        if (Files.exists(file)) {
            try {
                Config config = GSON.fromJson(Files.readString(file), Config.class);
                if (config != null) {
                    if (!isValidPrefix(config.commandPrefix)) config.commandPrefix = ",";
                    return config;
                }
            } catch (IOException | JsonParseException e) {
                LOGGER.warn("Could not read {}, using default settings", file, e);
            }
        }
        return new Config();
    }

    public void save(Path file) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            // Written aside then moved, so that a crash never leaves half a file
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(this));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("Could not save {}", file, e);
        }
    }

    /**
     * "/" is refused: it would block every server command.
     */
    public static boolean isValidPrefix(String prefix) {
        return prefix != null && !prefix.isBlank() && prefix.equals(prefix.strip())
                && prefix.length() <= 10 && !prefix.startsWith("/");
    }
}

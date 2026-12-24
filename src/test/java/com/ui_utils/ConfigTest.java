package com.ui_utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigTest {
    @TempDir
    Path folder;

    @Test
    void keepsTheSettings() {
        Path file = folder.resolve("config/ui_utils.json");
        Config config = new Config();
        config.commandPrefix = ".";
        config.enabled = false;
        config.save(file);

        Config loaded = Config.load(file);
        assertEquals(".", loaded.commandPrefix);
        assertFalse(loaded.enabled);
    }

    @Test
    void missingOrDamagedFileGivesTheDefaultSettings() throws IOException {
        Path file = folder.resolve("ui_utils.json");
        assertDefault(Config.load(file));
        for (String content : new String[]{"", "{", "[]", "null", "{\"commandPrefix\": \"/\"}", "{\"commandPrefix\": null}"}) {
            Files.writeString(file, content);
            assertDefault(Config.load(file));
        }
    }

    @Test
    void refusesPrefixesThatWouldBlockTheChat() {
        assertTrue(Config.isValidPrefix(","));
        assertTrue(Config.isValidPrefix("ui!"));
        assertFalse(Config.isValidPrefix(null));
        assertFalse(Config.isValidPrefix(""));
        assertFalse(Config.isValidPrefix(" "));
        assertFalse(Config.isValidPrefix("/"));
        assertFalse(Config.isValidPrefix("/ui"));
        assertFalse(Config.isValidPrefix("12345678901"));
    }

    private static void assertDefault(Config config) {
        assertEquals(",", config.commandPrefix);
        assertTrue(config.enabled);
    }
}

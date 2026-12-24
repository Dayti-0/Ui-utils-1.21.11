package com.ui_utils;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.network.packet.Packet;
import net.minecraft.screen.ScreenHandler;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class SharedVariables {
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("ui_utils.json");

    public static boolean sendUIPackets = true;
    public static boolean delayUIPackets = false;
    public static boolean shouldEditSign = true;

    public static ArrayList<Packet<?>> delayedUIPackets = new ArrayList<>();

    /** Slot used by the "Save GUI" and "Load GUI" buttons and by the restore key. */
    public static final String DEFAULT_SCREEN_SLOT = "default";
    public static Map<String, Screen> savedScreens = new LinkedHashMap<>();
    public static Map<String, ScreenHandler> savedScreenHandlers = new LinkedHashMap<>();

    public static boolean enabled = true;
    public static boolean bypassResourcePack = false;
    public static boolean resourcePackForceDeny = false;
    
    public static String commandPrefix = ",";
    public static int spamCount = 1;

    public static void loadConfig() {
        Config config = Config.load(CONFIG_FILE);
        enabled = config.enabled;
        commandPrefix = config.commandPrefix;
    }

    public static void saveConfig() {
        Config config = new Config();
        config.enabled = enabled;
        config.commandPrefix = commandPrefix;
        config.save(CONFIG_FILE);
    }
}

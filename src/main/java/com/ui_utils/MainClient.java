package com.ui_utils;

import com.ui_utils.features.PluginScanner;
import com.ui_utils.features.SavedScreens;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MainClient implements ClientModInitializer {
    /** Start of every message shown in the chat. */
    public static final String PREFIX = "§7[§c*§7] ";

    public static final Logger LOGGER = LoggerFactory.getLogger("ui-utils");

    public static KeyBinding restoreScreenKey;

    @Override
    public void onInitializeClient() {
        SharedVariables.loadConfig();
        UpdateUtils.checkForUpdates();

        restoreScreenKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Restore Screen", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "UI Utils"));

        ClientTickEvents.END_CLIENT_TICK.register((client) -> {
            PluginScanner.onTick();

            while (restoreScreenKey.wasPressed()) {
                SavedScreens.load(SharedVariables.DEFAULT_SCREEN_SLOT);
            }
        });

        // Minecraft turns off the windows of Java: the "Fabricate packet" button needs them
        if (!MinecraftClient.IS_SYSTEM_MAC) {
            System.setProperty("java.awt.headless", "false");
        }
    }

    /**
     * Shows a message in the chat, only on this client.
     */
    public static void sendMessage(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(Text.of(PREFIX + text), false);
        }
    }

    public static String getModVersion(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("null");
    }
}

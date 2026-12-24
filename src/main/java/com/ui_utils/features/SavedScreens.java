package com.ui_utils.features;

import com.ui_utils.SharedVariables;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.screen.ScreenHandler;

/**
 * GUIs kept in memory by "Save GUI" and the "screen" command.
 */
public class SavedScreens {
    /**
     * @return False if there is no GUI to save
     */
    public static boolean save(String slot) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen == null || mc.player == null) return false;

        SharedVariables.savedScreens.put(slot, mc.currentScreen);
        SharedVariables.savedScreenHandlers.put(slot, mc.player.currentScreenHandler);
        return true;
    }

    /**
     * @return False if nothing was saved in this slot, or if the player is not in game
     */
    public static boolean load(String slot) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Screen screen = SharedVariables.savedScreens.get(slot);
        ScreenHandler handler = SharedVariables.savedScreenHandlers.get(slot);
        if (screen == null || handler == null || mc.player == null) return false;

        mc.setScreen(screen);
        mc.player.currentScreenHandler = handler;
        return true;
    }
}

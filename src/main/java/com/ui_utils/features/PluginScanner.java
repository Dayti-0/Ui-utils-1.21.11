package com.ui_utils.features;

import com.mojang.brigadier.suggestion.Suggestion;
import com.ui_utils.MainClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.RequestCommandCompletionsC2SPacket;
import net.minecraft.network.packet.s2c.play.CommandSuggestionsS2CPacket;

import java.util.*;

public class PluginScanner {
    private static final Set<String> ANTICHEAT_LIST = Set.of(
        "nocheatplus", "negativity", "warden", "horizon", "illegalstack", 
        "coreprotect", "exploitsx", "vulcan", "abc", "spartan", "kauri", 
        "anticheatreloaded", "witherac", "godseye", "matrix", "wraith", 
        "antixrayheuristics", "grimac", "themis", "foxaddition", "guardianac", 
        "ggintegrity", "lightanticheat", "anarchyexploitfixes"
    );
    
    private static final Random RANDOM = new Random();
    private static boolean scanning = false;
    private static int scanId = 0;
    private static int ticksWaiting = 0;
    
    /**
     * @return False if there is no server, or if a scan is already running
     */
    public static boolean startScan() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (scanning || mc.getNetworkHandler() == null || mc.player == null) {
            return false;
        }

        scanning = true;
        ticksWaiting = 0;
        scanId = RANDOM.nextInt(200);

        mc.getNetworkHandler().sendPacket(new RequestCommandCompletionsC2SPacket(scanId, "ver "));
        return true;
    }
    
    public static void onTick() {
        if (!scanning) return;
        
        ticksWaiting++;
        if (ticksWaiting >= 60) {
            printResults(List.of());
        }
    }
    
    public static void onCommandSuggestions(CommandSuggestionsS2CPacket packet) {
        // Other answers are for the commands typed by the player
        if (!scanning || packet.id() != scanId) return;

        Set<String> plugins = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Suggestion suggestion : packet.getSuggestions().getList()) {
            String pluginName = suggestion.getText().trim();
            if (!pluginName.isEmpty()) {
                plugins.add(pluginName);
            }
        }
        printResults(plugins);
    }

    private static void printResults(Collection<String> plugins) {
        scanning = false;

        if (plugins.isEmpty()) {
            MainClient.sendMessage("§cNo plugins found or blocked");
            return;
        }

        List<String> names = new ArrayList<>();
        for (String plugin : plugins) {
            String lower = plugin.toLowerCase(Locale.ROOT);
            boolean highlighted = ANTICHEAT_LIST.contains(lower)
                    || lower.contains("exploit") || lower.contains("cheat") || lower.contains("illegal");
            names.add((highlighted ? "§4" : "§c") + plugin);
        }
        MainClient.sendMessage("Plugins §7(§c" + names.size() + "§7): " + String.join("§7, ", names));
    }
}

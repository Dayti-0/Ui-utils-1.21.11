package com.ui_utils;

import com.google.gson.Gson;
import com.ui_utils.gui.UpdateScreen;
import com.ui_utils.util.Versions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static com.ui_utils.MainClient.getModVersion;

public class UpdateUtils {
    private static final String LATEST_RELEASE_API = "https://api.github.com/repos/FrannnnDev/ui-utils-advanced/releases/latest";
    private static final String LATEST_RELEASE_PAGE = "https://github.com/FrannnnDev/ui-utils-advanced/releases/latest";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    public static boolean isOutdated;
    public static String version;
    public static boolean messageShown;
    public static final String currentVersion = getModVersion("ui-utils");

    /**
     * Looks for a new version in the background: the game never waits for the network.
     */
    public static void checkForUpdates() {
        HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(LATEST_RELEASE_API))
                .timeout(TIMEOUT)
                .header("Accept", "application/vnd.github.v3+json")
                .build();

        client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(UpdateUtils::readResponse)
                .exceptionally(e -> {
                    MainClient.LOGGER.warn("Failed to check for updates: {}", e.toString());
                    return null;
                });
    }

    private static void readResponse(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            MainClient.LOGGER.warn("Failed to check for updates. Status code: {}", response.statusCode());
            return;
        }
        GithubRelease release = new Gson().fromJson(response.body(), GithubRelease.class);
        String latestVersion = release == null ? null : release.getTagName();
        MainClient.LOGGER.info("Latest version: {} Current version: {}", latestVersion, currentVersion);

        if (Versions.isNewer(latestVersion, currentVersion)) {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.execute(() -> {
                version = latestVersion;
                isOutdated = true;
                // The title screen may already be open: rebuild it to show the update button
                if (mc.currentScreen instanceof TitleScreen screen) {
                    screen.resize(mc, screen.width, screen.height);
                }
            });
        }
    }

    public static void downloadUpdate() {
        MainClient.LOGGER.info("Opening download link...");
        Util.getOperatingSystem().open(URI.create(LATEST_RELEASE_PAGE));
        MinecraftClient.getInstance().setScreen(new UpdateScreen(Text.empty()));
    }
}

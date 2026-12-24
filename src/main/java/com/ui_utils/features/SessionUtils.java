package com.ui_utils.features;

import com.ui_utils.mixin.accessor.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

import java.util.UUID;

/**
 * Changes the session until the game is restarted. The access token is kept as it is.
 */
public class SessionUtils {
    public static final int MAX_USERNAME_LENGTH = 16;

    public static boolean isValidUsername(String username) {
        return !username.isEmpty() && username.length() <= MAX_USERNAME_LENGTH
                && username.chars().noneMatch(Character::isWhitespace);
    }

    public static void setUsername(String username) {
        Session old = MinecraftClient.getInstance().getSession();
        setSession(old, username, old.getUuidOrNull());
    }

    public static void setUuid(UUID uuid) {
        Session old = MinecraftClient.getInstance().getSession();
        setSession(old, old.getUsername(), uuid);
    }

    private static void setSession(Session old, String username, UUID uuid) {
        ((MinecraftClientAccessor) MinecraftClient.getInstance()).setSession(new Session(
                username, uuid, old.getAccessToken(), old.getXuid(), old.getClientId(), old.getAccountType()));
    }
}

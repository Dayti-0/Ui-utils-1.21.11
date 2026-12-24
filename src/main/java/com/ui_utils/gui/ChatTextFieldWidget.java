package com.ui_utils.gui;

import com.ui_utils.features.CommandSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ChatTextFieldWidget extends CustomTextFieldWidget {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    public ChatTextFieldWidget(TextRenderer textRenderer, int x, int y, int width, int height, Text text) {
        super(textRenderer, x, y, width, height, text);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            String text = this.getText().trim();
            this.setText("");
            submit(text);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static void submit(String text) {
        if (text.isEmpty() || CommandSystem.tryExecute(text) || mc.getNetworkHandler() == null) return;

        if (text.startsWith("/")) {
            mc.getNetworkHandler().sendChatCommand(text.substring(1));
        } else {
            mc.getNetworkHandler().sendChatMessage(text);
        }
    }
}

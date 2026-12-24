package com.ui_utils.gui;

import com.ui_utils.features.SessionUtils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Changes the username of the session until the game is restarted.
 */
public class UsernameScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget usernameField;
    private ButtonWidget applyButton;

    public UsernameScreen(Screen parent) {
        super(Text.of("Set Username"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        // init is called again when the window is resized: keep what was typed
        String username = this.usernameField != null ? this.usernameField.getText() : this.client.getSession().getUsername();

        this.applyButton = ButtonWidget.builder(Text.of("Apply"), button -> this.apply())
                .dimensions(centerX - 100, centerY + 10, 95, 20).build();

        this.usernameField = new TextFieldWidget(this.textRenderer, centerX - 100, centerY - 20, 200, 20, Text.of("Username"));
        this.usernameField.setMaxLength(SessionUtils.MAX_USERNAME_LENGTH);
        this.usernameField.setChangedListener(text -> this.applyButton.active = SessionUtils.isValidUsername(text.trim()));
        this.usernameField.setText(username);

        this.addDrawableChild(this.usernameField);
        this.addDrawableChild(this.applyButton);
        this.addDrawableChild(ButtonWidget.builder(Text.of("Cancel"), button -> this.close())
                .dimensions(centerX + 5, centerY + 10, 95, 20).build());
        this.setInitialFocus(this.usernameField);
    }

    private void apply() {
        String username = this.usernameField.getText().trim();
        if (SessionUtils.isValidUsername(username)) {
            SessionUtils.setUsername(username);
            this.close();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.usernameField.isFocused() && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            this.apply();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        this.client.setScreen(this.parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 40, UITheme.TEXT);
    }
}

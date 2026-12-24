package com.ui_utils.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Shown by the "Via+" button when the mod it opens is missing.
 */
public class ViaNotFoundScreen extends Screen {
    private final Screen parent;
    private final String message;

    public ViaNotFoundScreen(Screen parent, String message) {
        super(Text.of("ViaFabricPlus"));
        this.parent = parent;
        this.message = message;
    }

    @Override
    protected void init() {
        this.addDrawableChild(ButtonWidget.builder(Text.of("OK"), button -> this.close())
                .dimensions(this.width / 2 - 50, this.height / 2 + 20, 100, 20).build());
    }

    @Override
    public void close() {
        this.client.setScreen(this.parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 30, UITheme.TEXT);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.of(this.message), this.width / 2, this.height / 2, UITheme.TEXT_ERROR);
    }
}

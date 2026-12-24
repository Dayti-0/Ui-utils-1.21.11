package com.ui_utils.mixin;

import com.ui_utils.gui.CustomButtonWidget;
import com.ui_utils.gui.UsernameScreen;
import com.ui_utils.gui.ViaNotFoundScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.ui_utils.SharedVariables;
import net.fabricmc.loader.api.FabricLoader;

@Mixin(MultiplayerScreen.class)
public class MultiplayerScreenMixin extends Screen {
    private MultiplayerScreenMixin() {
        super(null);
    }

    @Inject(at = @At("RETURN"), method = "init", require = 0)
    private void replaceViaFabricPlusButton(CallbackInfo ci) {
        if (!SharedVariables.enabled) return;
        if (!FabricLoader.getInstance().isModLoaded("viafabricplus")) return;
        
        ButtonWidget vfpButton = null;
        for (var child : this.children()) {
            if (child instanceof ButtonWidget button) {
                String msg = button.getMessage().getString();
                if (msg.contains("ViaFabricPlus")) {
                    vfpButton = button;
                    break;
                }
            }
        }
        
        if (vfpButton != null) {
            final ButtonWidget originalButton = vfpButton;
            
            this.remove(vfpButton);
            
            int margin = 5;
            int spacing = 4;
            int buttonWidth = 50;
            int buttonHeight = 14;
            int rightX = this.width - margin - buttonWidth;
            int bottomY = this.height - 60;
            
            this.addDrawableChild(CustomButtonWidget.createSmall(rightX, bottomY + buttonHeight + spacing, buttonWidth, Text.of("Via+"), (button) -> {
                originalButton.onPress();
            }));
        }
    }

    @Inject(at = @At("TAIL"), method = "init")
    public void init(CallbackInfo ci) {
        if (SharedVariables.enabled) {
            MinecraftClient mc = MinecraftClient.getInstance();
            int margin = 5;
            int spacing = 4;
            int buttonWidth = 50;
            int buttonHeight = 14;
            int bottomY = this.height - 60;
            
            this.addDrawableChild(CustomButtonWidget.createSmall(margin, bottomY, buttonWidth, Text.empty(), (button) ->
                    SharedVariables.bypassResourcePack = !SharedVariables.bypassResourcePack)
                    .withLiveLabel(() -> SharedVariables.bypassResourcePack ? "§aBypass" : "Bypass")
                    .withTooltip("Tells the server that a required resource pack is loaded, without downloading it"));

            this.addDrawableChild(CustomButtonWidget.createSmall(margin, bottomY + buttonHeight + spacing, buttonWidth, Text.empty(), (button) ->
                    SharedVariables.resourcePackForceDeny = !SharedVariables.resourcePackForceDeny)
                    .withLiveLabel(() -> SharedVariables.resourcePackForceDeny ? "§aDeny" : "Deny")
                    .withTooltip("With Bypass: does the same for optional resource packs"));
            
            int rightX = this.width - margin - buttonWidth;
            
            this.addDrawableChild(CustomButtonWidget.createSmall(rightX, bottomY, buttonWidth, Text.of("User"), (button) -> {
                mc.setScreen(new UsernameScreen(this));
            }));
            
            if (!FabricLoader.getInstance().isModLoaded("viafabricplus")) {
                this.addDrawableChild(CustomButtonWidget.createSmall(rightX, bottomY + buttonHeight + spacing, buttonWidth, Text.of("Via+"), (button) -> {
                    boolean isViaFabric = FabricLoader.getInstance().isModLoaded("viafabric");
                    
                    if (isViaFabric) {
                        try {
                            Class<?> viaScreenClass = Class.forName("com.viaversion.fabric.mc121.gui.ViaConfigScreen");
                            Screen screen = (Screen) viaScreenClass.getConstructor(Screen.class).newInstance(this);
                            mc.setScreen(screen);
                        } catch (Exception e1) {
                            try {
                                Class<?> viaScreenClass = Class.forName("com.github.creeper123123321.viafabric.gui.ViaConfigScreen");
                                Screen screen = (Screen) viaScreenClass.getConstructor(Screen.class).newInstance(this);
                                mc.setScreen(screen);
                            } catch (Exception e2) {
                                mc.setScreen(new ViaNotFoundScreen(this, "Error opening ViaFabric"));
                            }
                        }
                    } else {
                        mc.setScreen(new ViaNotFoundScreen(this, "ViaFabric(Plus) not installed!"));
                    }
                }));
            }
        }
    }
}

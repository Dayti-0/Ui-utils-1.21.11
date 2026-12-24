package com.ui_utils.gui;

import com.mojang.serialization.JsonOps;
import com.ui_utils.MainClient;
import com.ui_utils.SharedVariables;
import com.ui_utils.features.PacketFactory;
import com.ui_utils.features.PacketQueue;
import com.ui_utils.features.SavedScreens;
import com.ui_utils.util.OverlayLayout;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Buttons, info panel and chat field added to the GUIs.
 */
public class Overlay {
    private static final int BOOK_WIDTH = 192;
    private static final int INFO_WIDTH = 56;
    private static final int INFO_LINE = 10;
    private static final int MAX_SPAM = 100;
    private static final String EMPTY_QUEUE = "§cNo packets in queue";

    private static final MinecraftClient mc = MinecraftClient.getInstance();

    /**
     * Adds the overlay to a book or a lectern.
     */
    public static void addToBook(Screen screen) {
        addTo(screen, bookLeft(screen));
    }

    /**
     * @param containerLeft Left edge of the container, that the buttons should not cover
     */
    public static void addTo(Screen screen, int containerLeft) {
        addButtons(screen, OverlayLayout.of(screen.height, containerLeft));

        ChatTextFieldWidget chatField = new ChatTextFieldWidget(mc.textRenderer, 6, screen.height - 18, 140, 12, Text.of("Chat..."));
        chatField.setMaxLength(256);
        screen.addDrawableChild(chatField);
    }

    /**
     * While the chat field is used, the keys must not close the inventory or move items.
     * @return False if the chat field does not have the focus
     */
    public static boolean handleKey(Screen screen, int keyCode, int scanCode, int modifiers) {
        if (!(screen.getFocused() instanceof ChatTextFieldWidget chatField) || !chatField.isFocused()) return false;

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            screen.setFocused(null);
        } else {
            chatField.keyPressed(keyCode, scanCode, modifiers);
        }
        return true;
    }

    private static void addButtons(Screen screen, OverlayLayout layout) {
        full(screen, layout, 0, "Close without packet", button -> mc.setScreen(null))
                .withTooltip("Closes the GUI client-side only: the server thinks it is still open");

        full(screen, layout, 1, "Desync", button -> {
            if (mc.getNetworkHandler() != null && mc.player != null) {
                mc.getNetworkHandler().sendPacket(new CloseHandledScreenC2SPacket(mc.player.currentScreenHandler.syncId));
            }
        }).withTooltip("Tells the server the GUI is closed but keeps it open here");

        full(screen, layout, 2, "", button -> SharedVariables.sendUIPackets = !SharedVariables.sendUIPackets)
                .withLiveLabel(() -> "Send packets: " + state(SharedVariables.sendUIPackets, "§f", "§c"))
                .withTooltip("When false, your clicks are not sent to the server");

        full(screen, layout, 3, "", button -> {
            SharedVariables.delayUIPackets = !SharedVariables.delayUIPackets;
            if (!SharedVariables.delayUIPackets && PacketQueue.size() > 0) {
                MainClient.sendMessage("Sent §c" + PacketQueue.flush() + " §7packets");
            }
        }).withLiveLabel(() -> "Delay packets: " + state(SharedVariables.delayUIPackets, "§a", "§f"))
                .withTooltip("When true, your clicks wait in the queue. They are sent when you turn it off");

        full(screen, layout, 4, "Leave & Send Packets", button -> {
            SharedVariables.delayUIPackets = false;
            PacketQueue.flush();
            mc.setScreen(null);
        }).withTooltip("Sends the whole queue, then closes the GUI");

        full(screen, layout, 5, "Fabricate packet", button -> PacketWindows.open())
                .withTooltip(MinecraftClient.IS_SYSTEM_MAC ? "Not available on Mac" : "Opens a window to write your own packet")
                .active = !MinecraftClient.IS_SYSTEM_MAC;

        full(screen, layout, 6, "Copy GUI Title JSON", button -> {
            if (mc.currentScreen != null) {
                mc.keyboard.setClipboard(getTextAsJson(mc.currentScreen.getTitle()));
                MainClient.sendMessage("Copied GUI title JSON to clipboard");
            }
        });

        left(screen, layout, 7, "Save GUI", button -> {
            if (SavedScreens.save(SharedVariables.DEFAULT_SCREEN_SLOT)) {
                MainClient.sendMessage("GUI saved");
            }
        }).withTooltip("Keeps this GUI in memory. Load it here or with the restore key");

        right(screen, layout, 7, "Load GUI", button -> {
            if (!SavedScreens.load(SharedVariables.DEFAULT_SCREEN_SLOT)) {
                MainClient.sendMessage("§cNo saved GUI");
            }
        });

        left(screen, layout, 8, "Clear Queue", button ->
                MainClient.sendMessage("Cleared §c" + PacketQueue.clear() + " §7packets"));

        right(screen, layout, 8, "", button -> {
        }).withLiveLabel(() -> "Queue: " + PacketQueue.size())
                .withTooltip("Packets waiting in the queue");

        left(screen, layout, 9, "Resync Inv", button -> {
            if (mc.player != null && PacketQueue.sendNow(PacketFactory.createResyncPacket(mc.player.currentScreenHandler))) {
                MainClient.sendMessage("Inventory resync requested");
            }
        }).withTooltip("Asks the server for the real content of the inventory");

        right(screen, layout, 9, "Disconnect", button -> {
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().getConnection().disconnect(Text.of("Disconnected"));
            }
        });

        int spamSide = 30;
        int spamX = OverlayLayout.MARGIN + spamSide + OverlayLayout.SPACING;
        int spamWidth = layout.buttonWidth() - 2 * (spamSide + OverlayLayout.SPACING);
        add(screen, layout, 10, OverlayLayout.MARGIN, spamSide, "-", button ->
                SharedVariables.spamCount = Math.max(1, SharedVariables.spamCount - 1));
        add(screen, layout, 10, spamX, spamWidth, "", button -> {
            int sent = PacketQueue.sendAll(SharedVariables.spamCount);
            MainClient.sendMessage(sent > 0 ? "Spammed §c" + sent + " §7packets" : EMPTY_QUEUE);
        }).withLiveLabel(() -> "Spam (x" + SharedVariables.spamCount + ")")
                .withTooltip("Sends the whole queue several times and keeps it");
        add(screen, layout, 10, spamX + spamWidth + OverlayLayout.SPACING, spamSide, "+", button ->
                SharedVariables.spamCount = Math.min(MAX_SPAM, SharedVariables.spamCount + 1));

        left(screen, layout, 11, "Send One", button -> MainClient.sendMessage(PacketQueue.sendFirst()
                ? "Sent 1 packet (§c" + PacketQueue.size() + "§7 left)" : EMPTY_QUEUE))
                .withTooltip("Sends the oldest packet of the queue");

        right(screen, layout, 11, "Pop Last", button -> MainClient.sendMessage(PacketQueue.removeLast()
                ? "Removed last packet (§c" + PacketQueue.size() + "§7 left)" : EMPTY_QUEUE))
                .withTooltip("Removes the newest packet of the queue without sending it");
    }

    private static CustomButtonWidget full(Screen screen, OverlayLayout layout, int row, String label, ButtonWidget.PressAction action) {
        return add(screen, layout, row, OverlayLayout.MARGIN, layout.buttonWidth(), label, action);
    }

    private static CustomButtonWidget left(Screen screen, OverlayLayout layout, int row, String label, ButtonWidget.PressAction action) {
        return add(screen, layout, row, OverlayLayout.MARGIN, layout.halfWidth(), label, action);
    }

    private static CustomButtonWidget right(Screen screen, OverlayLayout layout, int row, String label, ButtonWidget.PressAction action) {
        return add(screen, layout, row, layout.secondHalfX(), layout.halfWidth(), label, action);
    }

    private static CustomButtonWidget add(Screen screen, OverlayLayout layout, int row, int x, int width, String label, ButtonWidget.PressAction action) {
        CustomButtonWidget button = new CustomButtonWidget(x, layout.rowY(row), width, layout.buttonHeight(), Text.of(label), action);
        screen.addDrawableChild(button);
        return button;
    }

    private static String state(boolean value, String trueColor, String falseColor) {
        return (value ? trueColor : falseColor) + value;
    }

    /**
     * Draws the info panel over a lectern.
     */
    public static void renderBookInfo(DrawContext context, Screen screen) {
        renderInfo(context, screen, bookLeft(screen), 0, false, null);
    }

    /**
     * Draws the numbers needed to write a packet by hand.
     * @param slot The slot under the mouse, if any
     */
    public static void renderContainerInfo(DrawContext context, Screen screen, int containerLeft, int containerTop, @Nullable Slot slot) {
        renderInfo(context, screen, containerLeft, containerTop, true, slot);
    }

    private static void renderInfo(DrawContext context, Screen screen, int containerLeft, int containerTop, boolean showSlot, @Nullable Slot slot) {
        if (mc.player == null) return;

        ScreenHandler handler = mc.player.currentScreenHandler;
        int height = 4 + INFO_LINE * (showSlot ? 3 : 2);
        int x = OverlayLayout.of(screen.height, containerLeft)
                .infoX(screen.width, containerLeft, containerTop, INFO_WIDTH, height);
        int y = OverlayLayout.MARGIN;

        UITheme.drawPanel(context, x, y, INFO_WIDTH, height);
        context.drawText(mc.textRenderer, "Sync: " + handler.syncId, x + 4, y + 3, UITheme.TEXT, false);
        context.drawText(mc.textRenderer, "Rev: " + handler.getRevision(), x + 4, y + 3 + INFO_LINE, UITheme.TEXT, false);
        if (showSlot) {
            context.drawText(mc.textRenderer, "Slot: " + (slot == null ? "-" : slot.id), x + 4, y + 3 + 2 * INFO_LINE, UITheme.TEXT, false);
        }
    }

    private static int bookLeft(Screen screen) {
        return (screen.width - BOOK_WIDTH) / 2;
    }

    private static String getTextAsJson(Text text) {
        if (mc.world == null) return text.getString();
        return TextCodecs.CODEC.encodeStart(mc.world.getRegistryManager().getOps(JsonOps.INSTANCE), text)
                .result().map(Object::toString).orElseGet(text::getString);
    }
}

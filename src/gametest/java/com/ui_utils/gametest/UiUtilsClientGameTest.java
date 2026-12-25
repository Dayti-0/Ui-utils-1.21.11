package com.ui_utils.gametest;

import com.ui_utils.MainClient;
import com.ui_utils.SharedVariables;
import com.ui_utils.gui.ChatTextFieldWidget;
import com.ui_utils.gui.UITheme;
import com.ui_utils.gui.UpdateScreen;
import com.ui_utils.util.OverlayLayout;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.LecternScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.LecternScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.MixinEnvironment;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Starts a real client, creates a singleplayer world and checks the mod on screen.
 * Everything stays on this computer: no outside server is contacted by the tests.
 */
public class UiUtilsClientGameTest implements FabricClientGameTest {
    private final List<String> failures = new ArrayList<>();
    private final SimpleInventory chest = new SimpleInventory(54);

    private ClientGameTestContext context;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;

        // Applies every mixin at once: a missing target fails here, not in the middle of a game
        check("mixins", () -> context.runOnClient(mc -> MixinEnvironment.getCurrentEnvironment().audit()));
        check("username button", this::usernameButtonChangesTheSession);
        check("resource pack buttons", this::resourcePackButtonsKeepTheirColor);
        check("update screen", this::updateScreenOpens);

        this.world = context.worldBuilder().create();
        this.world.getClientWorld().waitForChunksRender();

        check("overlay", this::overlayFitsTheScreen);
        check("hotbar key", this::hotbarKeySwapsOnce);
        check("packet queue", this::queueSendsItsPackets);
        check("blocked packets", this::blockedPacketsStayOnTheClient);
        check("resync", this::resyncRestoresTheInventory);
        check("command in a GUI", this::commandFromTheOverlayChatField);
        check("command in the creative inventory", this::commandFromTheCreativeInventory);
        check("saved screen", this::savedScreenIsLoadedFromChat);
        check("lectern", this::lecternHasOneOverlay);
        check("packet window", this::packetWindowSendsOnce);
        this.world.close();

        // Leaves the world by itself: no world.close() afterwards
        context.worldBuilder().create().getClientWorld().waitForChunksRender();
        check("joinserver", this::joinServerLeavesTheWorld);

        if (!failures.isEmpty()) {
            throw new AssertionError(failures.size() + " failure(s):\n- " + String.join("\n- ", failures));
        }
    }

    private void check(String name, Runnable test) {
        try {
            test.run();
            MainClient.LOGGER.info("[test] OK {}", name);
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            MainClient.LOGGER.error("[test] FAILED {}", name, t);
            failures.add(name + ": " + cause);
        }
        context.runOnClient(mc -> {
            SharedVariables.enabled = true;
            SharedVariables.sendUIPackets = true;
            SharedVariables.delayUIPackets = false;
            SharedVariables.delayedUIPackets.clear();
            SharedVariables.commandPrefix = ",";
            SharedVariables.spamCount = 1;
            if (mc.player != null) {
                mc.player.closeHandledScreen();
            } else {
                mc.setScreen(new TitleScreen());
            }
        });
        context.waitTicks(3);
    }

    private void usernameButtonChangesTheSession() {
        context.setScreen(() -> new MultiplayerScreen(new TitleScreen()));
        press("User");
        context.waitTicks(2);
        expectText("username", "title", mc -> new int[]{mc.currentScreen.width / 2 - 40, mc.currentScreen.height / 2 - 40, 80, 9});
        context.runOnClient(mc -> child(mc.currentScreen, TextFieldWidget.class).setText("TestUiUtils"));
        press("Apply");
        String name = context.computeOnClient(mc -> mc.getSession().getUsername());
        expect(name.equals("TestUiUtils"), "the username is still " + name);
    }

    private void resourcePackButtonsKeepTheirColor() {
        context.setScreen(() -> new MultiplayerScreen(new TitleScreen()));
        press("Bypass");
        context.setScreen(() -> new MultiplayerScreen(new TitleScreen()));
        context.waitTicks(2);
        context.takeScreenshot("multiplayer");
        String label = context.computeOnClient(mc -> button(mc.currentScreen, "Bypass").getMessage().getString());
        press("Bypass");
        expect(label.startsWith("§a"), "Bypass is on but its button is not green after reopening the screen");
    }

    private void updateScreenOpens() {
        context.setScreen(() -> new UpdateScreen(Text.empty()));
        context.waitTicks(2);
        expectText("update", "title", mc -> new int[]{mc.currentScreen.width / 2 - 50, 72, 100, 9});
    }

    private void overlayFitsTheScreen() {
        openChest();
        hoverFirstSlot();
        expectText("chest", "info panel", mc -> {
            int left = (mc.currentScreen.width - 176) / 2;
            int top = (mc.currentScreen.height - 222) / 2;
            int x = OverlayLayout.of(mc.currentScreen.height, left).infoX(mc.currentScreen.width, left, top, 56, 34);
            return new int[]{x, OverlayLayout.MARGIN, 56, 34};
        });
        context.runOnClient(mc -> {
            Screen screen = mc.currentScreen;
            int chatTop = child(screen, ChatTextFieldWidget.class).getY() - 3;
            int chestLeft = (screen.width - 176) / 2;
            for (Element element : screen.children()) {
                if (element instanceof ButtonWidget button) {
                    String label = button.getMessage().getString();
                    expect(button.getY() + button.getHeight() <= chatTop, label + " is under the chat field");
                    expect(button.getX() + button.getWidth() <= chestLeft, label + " covers the chest");
                }
            }
        });
    }

    private void hotbarKeySwapsOnce() {
        openChest();
        hoverFirstSlot();
        context.getInput().pressKey(GLFW.GLFW_KEY_1);
        context.waitTicks(5);
        boolean moved = onServer(player -> player.getInventory().getStack(0).isOf(Items.DIAMOND));
        expect(moved, "the diamond did not reach the hotbar");
    }

    private void queueSendsItsPackets() {
        openChest();
        press("Delay packets");
        clickFirstSlot();
        clickFirstSlot();
        expect(queueSize() == 2, "2 clicks expected in the queue, found " + queueSize());
        context.waitTicks(2);
        context.takeScreenshot("queue");

        press("Send One");
        expect(queueSize() == 1, "Send One must leave 1 packet, found " + queueSize());
        context.waitTicks(5);
        expect(serverCursorHasDiamond(), "the server did not receive the click of Send One");

        press("Spam");
        expect(queueSize() == 1, "Spam must not change the queue, found " + queueSize());
        context.waitTicks(5);
        expect(!serverCursorHasDiamond(), "the server did not receive the click of Spam");

        press("Pop Last");
        expect(queueSize() == 0, "Pop Last must empty the queue");
    }

    private void blockedPacketsStayOnTheClient() {
        openChest();
        press("Send packets");
        clickFirstSlot();
        context.waitTicks(5);
        expect(!serverCursorHasDiamond(), "the server received a blocked click");
    }

    private void resyncRestoresTheInventory() {
        openChest();
        context.runOnClient(mc -> mc.player.currentScreenHandler.getSlot(0).setStackNoCallbacks(new ItemStack(Items.DIRT)));
        press("Resync Inv");
        context.waitTicks(5);
        boolean restored = context.computeOnClient(mc -> mc.player.currentScreenHandler.getSlot(0).getStack().isOf(Items.DIAMOND));
        expect(restored, "the server did not correct the slot changed on the client");
    }

    private void commandFromTheOverlayChatField() {
        openChest();
        typeInOverlay(",prefix ;");
        String prefix = context.computeOnClient(mc -> SharedVariables.commandPrefix);
        expect(prefix.equals(";"), "the command was not executed");
        try {
            String saved = Files.readString(FabricLoader.getInstance().getConfigDir().resolve("ui_utils.json"));
            expect(saved.contains("\";\""), "the prefix was not saved: " + saved);
        } catch (IOException e) {
            throw new AssertionError("the settings were not saved", e);
        }
        boolean open = context.computeOnClient(mc -> mc.currentScreen instanceof GenericContainerScreen);
        expect(open, "typing in the chat field closed the chest");
    }

    private void commandFromTheCreativeInventory() {
        world.getServer().runCommand("gamemode creative @a");
        context.waitFor(mc -> mc.player.getAbilities().creativeMode);
        context.setScreen(() -> {
            var player = MinecraftClient.getInstance().player;
            return new CreativeInventoryScreen(player, player.networkHandler.getEnabledFeatures(), false);
        });
        context.waitTicks(2);
        typeInOverlay(",prefix !");
        context.takeScreenshot("creative");
        String prefix = context.computeOnClient(mc -> SharedVariables.commandPrefix);
        world.getServer().runCommand("gamemode survival @a");
        context.waitFor(mc -> !mc.player.getAbilities().creativeMode);
        expect(prefix.equals("!"), "the command was not executed");
    }

    private void savedScreenIsLoadedFromChat() {
        openChest();
        press("Save GUI");
        context.runOnClient(mc -> mc.player.closeHandledScreen());
        context.setScreen(() -> new ChatScreen(""));
        context.getInput().typeChars(",screen load default");
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        context.waitTicks(3);
        String shown = context.computeOnClient(mc -> String.valueOf(mc.currentScreen));
        boolean loaded = context.computeOnClient(mc -> mc.currentScreen instanceof GenericContainerScreen);
        expect(loaded, "the saved GUI did not stay open, current screen: " + shown);
    }

    private void lecternHasOneOverlay() {
        world.getServer().runOnServer(server -> player(server).openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inventory, player) -> new LecternScreenHandler(syncId), Text.literal("Lectern"))));
        context.waitForScreen(LecternScreen.class);
        context.waitTicks(3);
        context.takeScreenshot("lectern");
        long fields = context.computeOnClient(mc -> mc.currentScreen.children().stream()
                .filter(ChatTextFieldWidget.class::isInstance).count());
        expect(fields == 1, "1 chat field expected, found " + fields);
    }

    /** One click takes the diamond, a second one would put it back. */
    private void packetWindowSendsOnce() {
        openChest();
        press("Fabricate packet");
        clickInWindow("Choose Packet", "Click Slot");
        JFrame frame = window("Click Slot Packet");
        List<JTextField> fields = Arrays.stream(frame.getContentPane().getComponents())
                .filter(JTextField.class::isInstance).map(JTextField.class::cast).toList();
        String syncId = String.valueOf(context.<Integer, RuntimeException>computeOnClient(mc -> mc.player.currentScreenHandler.syncId));
        expect(fields.get(0).getText().equals(syncId), "the sync id is not filled in");
        onSwing(() -> fields.get(2).setText("0"));
        clickInWindow("Click Slot Packet", "Send");
        context.waitTicks(10);
        boolean taken = serverCursorHasDiamond();
        onSwing(frame::dispose);
        expect(taken, "the server did not receive the click exactly once");
    }

    /** Nothing listens on port 1: the connection fails, but it has to be attempted. */
    private void joinServerLeavesTheWorld() {
        context.setScreen(() -> new ChatScreen(""));
        context.getInput().typeChars(",joinserver 127.0.0.1:1");
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        context.waitFor(mc -> mc.world == null && mc.currentScreen instanceof DisconnectedScreen, 600);
    }

    // --- Tools --------------------------------------------------------------------------------

    /** Opens a double chest on the server, with a diamond in the first slot. */
    private void openChest() {
        world.getServer().runOnServer(server -> {
            chest.clear();
            chest.setStack(0, new ItemStack(Items.DIAMOND));
            player(server).getInventory().clear();
            player(server).openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inventory, player) -> GenericContainerScreenHandler.createGeneric9x6(syncId, inventory, chest),
                    Text.literal("Test chest")));
        });
        context.waitForScreen(GenericContainerScreen.class);
        context.waitFor(mc -> mc.player.currentScreenHandler.getSlot(0).getStack().isOf(Items.DIAMOND));
        context.waitTicks(2);
    }

    /** Moves the mouse over the first slot of the chest (176 x 222 in the middle of the screen). */
    private void hoverFirstSlot() {
        double[] position = context.computeOnClient(mc -> {
            double scaleX = (double) mc.getWindow().getWidth() / mc.getWindow().getScaledWidth();
            double scaleY = (double) mc.getWindow().getHeight() / mc.getWindow().getScaledHeight();
            return new double[]{((mc.currentScreen.width - 176) / 2 + 16) * scaleX, ((mc.currentScreen.height - 222) / 2 + 26) * scaleY};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(3);
    }

    /**
     * Takes a screenshot and looks for the color of the texts: a text drawn without opacity, or under
     * a panel, gives no error in the game.
     * @param area x, y, width and height of the text, in GUI pixels
     */
    private void expectText(String screenshot, String what, Function<MinecraftClient, int[]> area) {
        int[] box = context.computeOnClient(area::apply);
        int screenWidth = context.<Integer, RuntimeException>computeOnClient(mc -> mc.currentScreen.width);
        BufferedImage image;
        try {
            image = ImageIO.read(context.takeScreenshot(screenshot).toFile());
        } catch (IOException e) {
            throw new AssertionError("the screenshot can not be read", e);
        }

        double scale = (double) image.getWidth() / screenWidth;
        int found = 0;
        for (int y = (int) (box[1] * scale); y < (box[1] + box[3]) * scale; y++) {
            for (int x = (int) (box[0] * scale); x < (box[0] + box[2]) * scale; x++) {
                if (isTextColor(image.getRGB(x, y))) found++;
            }
        }
        expect(found >= 20 * scale * scale, screenshot + ": " + what + " not visible (" + found + " pixels)");
    }

    private static boolean isTextColor(int color) {
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs((color >> shift & 0xFF) - (UITheme.TEXT >> shift & 0xFF)) > 4) return false;
        }
        return true;
    }

    private void clickFirstSlot() {
        context.runOnClient(mc -> mc.interactionManager.clickSlot(
                mc.player.currentScreenHandler.syncId, 0, 0, SlotActionType.PICKUP, mc.player));
    }

    private void typeInOverlay(String text) {
        context.runOnClient(mc -> mc.currentScreen.setFocused(child(mc.currentScreen, ChatTextFieldWidget.class)));
        context.getInput().typeChars(text);
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        context.waitTicks(2);
    }

    private int queueSize() {
        return context.<Integer, RuntimeException>computeOnClient(mc -> SharedVariables.delayedUIPackets.size());
    }

    private boolean serverCursorHasDiamond() {
        return onServer(player -> player.currentScreenHandler.getCursorStack().isOf(Items.DIAMOND));
    }

    private boolean onServer(java.util.function.Predicate<ServerPlayerEntity> question) {
        return world.getServer().<Boolean, RuntimeException>computeOnServer(server -> question.test(player(server)));
    }

    private void press(String label) {
        context.runOnClient(mc -> button(mc.currentScreen, label).onPress());
    }

    private static ButtonWidget button(Screen screen, String label) {
        for (Element element : screen.children()) {
            if (element instanceof ButtonWidget button
                    && button.getMessage().getString().replaceAll("§.", "").startsWith(label)) {
                return button;
            }
        }
        throw new AssertionError("button not found: " + label);
    }

    private static <T> T child(Screen screen, Class<T> type) {
        for (Element element : screen.children()) {
            if (type.isInstance(element)) {
                return type.cast(element);
            }
        }
        throw new AssertionError(type.getSimpleName() + " not found");
    }

    private static ServerPlayerEntity player(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().get(0);
    }

    private JFrame window(String title) {
        for (int i = 0; i < 100; i++) {
            for (Window window : Window.getWindows()) {
                if (window instanceof JFrame frame && frame.isShowing() && frame.getTitle().equals(title)) {
                    return frame;
                }
            }
            context.waitTick();
        }
        throw new AssertionError("window not found: " + title);
    }

    private void clickInWindow(String title, String label) {
        for (Component component : window(title).getContentPane().getComponents()) {
            if (component instanceof JButton button && button.getText().equals(label)) {
                onSwing(button::doClick);
                return;
            }
        }
        throw new AssertionError("button not found in " + title + ": " + label);
    }

    private static void onSwing(Runnable action) {
        try {
            SwingUtilities.invokeAndWait(action);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private static void expect(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}

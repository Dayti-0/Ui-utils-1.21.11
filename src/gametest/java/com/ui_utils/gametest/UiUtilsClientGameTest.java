package com.ui_utils.gametest;

import com.ui_utils.MainClient;
import com.ui_utils.SharedVariables;
import com.ui_utils.gui.ChatTextFieldWidget;
import com.ui_utils.gui.UpdateScreen;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.util.ArrayList;
import java.util.List;

/**
 * Démarre un vrai client, crée un monde solo et vérifie le mod à l'écran.
 * Tout se passe en local : aucun serveur extérieur n'est contacté.
 */
public class UiUtilsClientGameTest implements FabricClientGameTest {
    private final List<String> failures = new ArrayList<>();
    private final SimpleInventory chest = new SimpleInventory(54);

    private ClientGameTestContext context;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        this.context = context;

        // Applique tous les mixins d'un coup : une cible introuvable échoue ici, pas en pleine partie
        check("mixins", () -> context.runOnClient(mc -> MixinEnvironment.getCurrentEnvironment().audit()));
        check("nom d'utilisateur", this::usernameButtonChangesTheSession);
        check("ecran de mise a jour", this::updateScreenShowsItsButtons);

        this.world = context.worldBuilder().create();
        this.world.getClientWorld().waitForChunksRender();

        check("superposition", this::overlayFitsTheScreen);
        check("touche de barre rapide", this::hotbarKeySwapsOnce);
        check("file d'attente", this::queueSendsItsPackets);
        check("paquet fabrique", this::clickSlotPacketIsCreated);
        check("resynchronisation", this::resyncRestoresTheInventory);
        check("commande dans une interface", this::commandFromTheOverlayChatField);
        check("ecran sauvegarde", this::savedScreenIsLoadedFromChat);
        check("pupitre", this::lecternHasOneOverlay);

        this.world.close();

        if (!failures.isEmpty()) {
            throw new AssertionError(failures.size() + " échec(s) :\n- " + String.join("\n- ", failures));
        }
    }

    private void check(String name, Runnable test) {
        try {
            test.run();
            MainClient.LOGGER.info("[test] OK    {}", name);
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            MainClient.LOGGER.error("[test] ECHEC {}", name, t);
            failures.add(name + " : " + cause);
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
        context.waitTicks(2);
        context.takeScreenshot("multijoueur");
        press("User");
        context.waitTicks(2);
        context.takeScreenshot("nom-utilisateur");
        context.runOnClient(mc -> child(mc.currentScreen, TextFieldWidget.class).setText("TestUiUtils"));
        press("Apply");
        String name = context.computeOnClient(mc -> mc.getSession().getUsername());
        expect(name.equals("TestUiUtils"), "le nom est resté « " + name + " »");
    }

    private void updateScreenShowsItsButtons() {
        context.setScreen(() -> new UpdateScreen(Text.empty()));
        context.waitTicks(2);
        context.takeScreenshot("mise-a-jour");
    }

    private void overlayFitsTheScreen() {
        openChest();
        context.takeScreenshot("coffre");
        context.runOnClient(mc -> {
            Screen screen = mc.currentScreen;
            ChatTextFieldWidget chat = child(screen, ChatTextFieldWidget.class);
            for (Element element : screen.children()) {
                if (element instanceof ButtonWidget button) {
                    expect(button.getY() + button.getHeight() <= chat.getY() - 2,
                            "« " + button.getMessage().getString() + " » déborde (écran de " + screen.height + ")");
                }
            }
        });
    }

    private void hotbarKeySwapsOnce() {
        openChest();
        hoverFirstSlot();
        context.getInput().pressKey(GLFW.GLFW_KEY_1);
        context.waitTicks(5);
        boolean moved = world.getServer().computeOnServer(server -> player(server).getInventory().getStack(0).isOf(Items.DIAMOND));
        expect(moved, "le diamant n'est pas arrivé dans la barre rapide");
    }

    private void queueSendsItsPackets() {
        openChest();
        press("Delay packets");
        clickFirstSlot();
        clickFirstSlot();
        expect(queueSize() == 2, "2 clics attendus dans la file, trouvé " + queueSize());
        context.takeScreenshot("file-d-attente");

        press("Send One");
        expect(queueSize() == 1, "Send One doit laisser 1 paquet, il en reste " + queueSize());
        context.waitTicks(5);
        boolean picked = world.getServer().computeOnServer(server -> player(server).currentScreenHandler.getCursorStack().isOf(Items.DIAMOND));
        expect(picked, "le serveur n'a pas reçu le clic de Send One");

        press("Spam");
        expect(queueSize() == 1, "Spam ne doit pas changer la file, elle contient " + queueSize());
        press("Pop Last");
        expect(queueSize() == 0, "Pop Last doit vider la file");
    }

    private void clickSlotPacketIsCreated() {
        Object packet = context.computeOnClient(mc -> MainClient.createClickSlotPacket(
                1, 1, 0, 0, SlotActionType.PICKUP, ItemStack.EMPTY, new Int2ObjectArrayMap<>()));
        expect(packet != null, "le paquet Click Slot n'a pas pu être créé");
    }

    private void resyncRestoresTheInventory() {
        openChest();
        context.runOnClient(mc -> mc.player.currentScreenHandler.getSlot(0).setStackNoCallbacks(new ItemStack(Items.DIRT)));
        press("Resync Inv");
        context.waitTicks(5);
        boolean restored = context.computeOnClient(mc -> mc.player.currentScreenHandler.getSlot(0).getStack().isOf(Items.DIAMOND));
        expect(restored, "la case modifiée côté client n'a pas été corrigée par le serveur");
    }

    private void commandFromTheOverlayChatField() {
        openChest();
        context.runOnClient(mc -> {
            ChatTextFieldWidget chat = child(mc.currentScreen, ChatTextFieldWidget.class);
            mc.currentScreen.setFocused(chat);
            chat.setText(",prefix ;");
        });
        context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        String prefix = context.computeOnClient(mc -> SharedVariables.commandPrefix);
        expect(prefix.equals(";"), "la commande est partie dans le chat au lieu d'être exécutée");
    }

    private void savedScreenIsLoadedFromChat() {
        openChest();
        press("Save GUI");
        context.runOnClient(mc -> mc.player.closeHandledScreen());
        context.setScreen(() -> new ChatScreen(""));
        context.runOnClient(mc -> ((ChatScreen) mc.currentScreen).sendMessage(",screen load default", false));
        context.waitTicks(2);
        boolean shown = context.computeOnClient(mc -> mc.currentScreen instanceof GenericContainerScreen);
        expect(shown, "l'interface sauvegardée s'est refermée aussitôt");
    }

    private void lecternHasOneOverlay() {
        world.getServer().runOnServer(server -> player(server).openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inventory, player) -> new LecternScreenHandler(syncId), Text.literal("Pupitre"))));
        context.waitForScreen(LecternScreen.class);
        context.waitTicks(3);
        context.takeScreenshot("pupitre");
        long fields = context.computeOnClient(mc -> mc.currentScreen.children().stream()
                .filter(ChatTextFieldWidget.class::isInstance).count());
        expect(fields == 1, "1 champ de chat attendu, trouvé " + fields);
    }

    // --- Outils -------------------------------------------------------------------------------

    /** Ouvre un grand coffre côté serveur, avec un diamant dans la première case. */
    private void openChest() {
        world.getServer().runOnServer(server -> {
            chest.clear();
            chest.setStack(0, new ItemStack(Items.DIAMOND));
            player(server).getInventory().clear();
            player(server).openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inventory, player) -> GenericContainerScreenHandler.createGeneric9x6(syncId, inventory, chest),
                    Text.literal("Coffre de test")));
        });
        context.waitForScreen(GenericContainerScreen.class);
        context.waitFor(mc -> mc.player.currentScreenHandler.getSlot(0).getStack().isOf(Items.DIAMOND));
        context.waitTicks(2);
    }

    /** Place la souris sur la première case du coffre (fenêtre de 176 x 222). */
    private void hoverFirstSlot() {
        double[] position = context.computeOnClient(mc -> {
            double scaleX = (double) mc.getWindow().getWidth() / mc.getWindow().getScaledWidth();
            double scaleY = (double) mc.getWindow().getHeight() / mc.getWindow().getScaledHeight();
            return new double[]{((mc.currentScreen.width - 176) / 2 + 16) * scaleX, ((mc.currentScreen.height - 222) / 2 + 26) * scaleY};
        });
        context.getInput().setCursorPos(position[0], position[1]);
        context.waitTicks(3);
    }

    private void clickFirstSlot() {
        context.runOnClient(mc -> mc.interactionManager.clickSlot(
                mc.player.currentScreenHandler.syncId, 0, 0, SlotActionType.PICKUP, mc.player));
    }

    private int queueSize() {
        return context.computeOnClient(mc -> SharedVariables.delayedUIPackets.size());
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
        throw new AssertionError("bouton « " + label + " » introuvable");
    }

    private static <T> T child(Screen screen, Class<T> type) {
        for (Element element : screen.children()) {
            if (type.isInstance(element)) {
                return type.cast(element);
            }
        }
        throw new AssertionError(type.getSimpleName() + " introuvable");
    }

    private static ServerPlayerEntity player(net.minecraft.server.MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().get(0);
    }

    private static void expect(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}

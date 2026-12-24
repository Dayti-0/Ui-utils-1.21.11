package com.ui_utils.gui;

import com.ui_utils.MainClient;
import com.ui_utils.features.PacketFactory;
import com.ui_utils.features.PacketQueue;
import com.ui_utils.util.NumberInput;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ButtonClickC2SPacket;
import net.minecraft.screen.slot.SlotActionType;

import javax.swing.*;
import java.awt.*;
import java.util.OptionalInt;

/**
 * External windows of the "Fabricate packet" button. Swing works on its own thread:
 * everything that touches the game goes back to the client thread.
 */
public class PacketWindows {
    private static final int MAX_TIMES = 1000;
    private static final int STATUS_DELAY_MS = 1500;

    private static final Font MONOSPACE = new Font(Font.MONOSPACED, Font.PLAIN, 10);
    private static final Color DARK_WHITE = new Color(220, 220, 220);

    /**
     * Opens the window to choose the packet. Called on the client thread.
     */
    public static void open() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        int syncId = mc.player.currentScreenHandler.syncId;
        int revision = mc.player.currentScreenHandler.getRevision();
        SwingUtilities.invokeLater(() -> {
            try {
                showChooser(syncId, revision);
            } catch (HeadlessException e) {
                MainClient.LOGGER.error("Cannot open a window on this system", e);
                mc.execute(() -> MainClient.sendMessage("§cCannot open a window on this system"));
            }
        });
    }

    private static void showChooser(int syncId, int revision) {
        JFrame frame = createFrame("Choose Packet", 450, 100);

        JButton clickSlotButton = createButton("Click Slot", 100, 25, 110);
        clickSlotButton.addActionListener(event -> {
            frame.dispose();
            showClickSlotFrame(syncId, revision);
        });

        JButton buttonClickButton = createButton("Button Click", 250, 25, 110);
        buttonClickButton.addActionListener(event -> {
            frame.dispose();
            showButtonClickFrame(syncId);
        });

        frame.add(clickSlotButton);
        frame.add(buttonClickButton);
        frame.setVisible(true);
    }

    private static void showClickSlotFrame(int syncId, int revision) {
        JFrame frame = createFrame("Click Slot Packet", 450, 300);
        JTextField syncIdField = addField(frame, "Sync Id:", 25, String.valueOf(syncId));
        JTextField revisionField = addField(frame, "Revision:", 50, String.valueOf(revision));
        JTextField slotField = addField(frame, "Slot:", 75, "");
        JTextField buttonField = addField(frame, "Button:", 100, "0");
        JTextField timesToSendField = addField(frame, "Times to send:", 190, "1");

        frame.add(createLabel("Action:", 125));
        JComboBox<SlotActionType> actionField = new JComboBox<>(SlotActionType.values());
        actionField.setFocusable(false);
        actionField.setBorder(BorderFactory.createEmptyBorder());
        actionField.setBackground(DARK_WHITE);
        actionField.setFont(MONOSPACE);
        actionField.setBounds(125, 125, 100, 20);
        frame.add(actionField);

        addSendRow(frame, 150, timesToSendField, () -> {
            OptionalInt sync = NumberInput.parse(syncIdField.getText(), 0, Integer.MAX_VALUE);
            OptionalInt rev = NumberInput.parse(revisionField.getText(), 0, Short.MAX_VALUE);
            OptionalInt slot = NumberInput.parse(slotField.getText(), Short.MIN_VALUE, Short.MAX_VALUE);
            OptionalInt button = NumberInput.parse(buttonField.getText(), Byte.MIN_VALUE, Byte.MAX_VALUE);
            if (sync.isEmpty() || rev.isEmpty() || slot.isEmpty() || button.isEmpty()) return null;

            return PacketFactory.createClickSlotPacket(sync.getAsInt(), rev.getAsInt(), slot.getAsInt(), button.getAsInt(),
                    (SlotActionType) actionField.getSelectedItem());
        });
        frame.setVisible(true);
    }

    private static void showButtonClickFrame(int syncId) {
        JFrame frame = createFrame("Button Click Packet", 450, 250);
        JTextField syncIdField = addField(frame, "Sync Id:", 25, String.valueOf(syncId));
        JTextField buttonIdField = addField(frame, "Button Id:", 50, "");
        JTextField timesToSendField = addField(frame, "Times to send:", 130, "1");

        addSendRow(frame, 95, timesToSendField, () -> {
            OptionalInt sync = NumberInput.parse(syncIdField.getText(), 0, Integer.MAX_VALUE);
            OptionalInt button = NumberInput.parse(buttonIdField.getText(), 0, Integer.MAX_VALUE);
            return sync.isEmpty() || button.isEmpty() ? null : new ButtonClickC2SPacket(sync.getAsInt(), button.getAsInt());
        });
        frame.setVisible(true);
    }

    /** Returns null if a field is wrong. */
    private interface PacketReader {
        Packet<?> read();
    }

    private static void addSendRow(JFrame frame, int y, JTextField timesToSendField, PacketReader reader) {
        JButton sendButton = createButton("Send", 25, y, 75);

        JCheckBox delayBox = new JCheckBox("Delay");
        delayBox.setBounds(115, y, 85, 20);
        delayBox.setFont(MONOSPACE);
        delayBox.setFocusable(false);

        JLabel statusLabel = new JLabel();
        statusLabel.setFont(MONOSPACE);
        statusLabel.setBounds(210, y, 220, 20);

        Timer hideStatus = new Timer(STATUS_DELAY_MS, event -> statusLabel.setText(""));
        hideStatus.setRepeats(false);

        sendButton.addActionListener(event -> {
            Packet<?> packet = reader.read();
            OptionalInt times = NumberInput.parse(timesToSendField.getText(), 1, MAX_TIMES);
            if (packet == null || times.isEmpty()) {
                showStatus(statusLabel, hideStatus, false, "Invalid!");
                return;
            }

            boolean delay = delayBox.isSelected();
            MinecraftClient.getInstance().submit(() -> sendOrQueue(packet, times.getAsInt(), delay))
                    .thenAccept(done -> SwingUtilities.invokeLater(() -> showStatus(statusLabel, hideStatus, done,
                            !done ? "Must be connected to a server!" : delay ? "Added to the queue!" : "Sent!")));
        });

        frame.getRootPane().setDefaultButton(sendButton);
        frame.add(sendButton);
        frame.add(delayBox);
        frame.add(statusLabel);
    }

    private static boolean sendOrQueue(Packet<?> packet, int times, boolean delay) {
        if (MinecraftClient.getInstance().getNetworkHandler() == null) return false;
        for (int i = 0; i < times; i++) {
            if (delay) {
                PacketQueue.add(packet);
            } else {
                PacketQueue.sendNow(packet);
            }
        }
        return true;
    }

    private static void showStatus(JLabel label, Timer hideStatus, boolean success, String text) {
        label.setForeground((success ? Color.GREEN : Color.RED).darker());
        label.setText(text);
        hideStatus.restart();
    }

    private static JFrame createFrame(String title, int width, int height) {
        JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setSize(width, height);
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setLayout(null);
        return frame;
    }

    private static JTextField addField(JFrame frame, String label, int y, String value) {
        JTextField field = new JTextField(value);
        field.setFont(MONOSPACE);
        field.setBounds(125, y, 100, 20);
        frame.add(createLabel(label, y));
        frame.add(field);
        return field;
    }

    private static JLabel createLabel(String text, int y) {
        JLabel label = new JLabel(text);
        label.setFont(MONOSPACE);
        label.setBounds(25, y, 100, 20);
        return label;
    }

    private static JButton createButton(String label, int x, int y, int width) {
        JButton button = new JButton(label);
        button.setFocusable(false);
        button.setBorder(BorderFactory.createEtchedBorder());
        button.setBackground(DARK_WHITE);
        button.setFont(MONOSPACE);
        button.setBounds(x, y, width, 20);
        return button;
    }
}

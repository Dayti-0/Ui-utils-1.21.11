package com.ui_utils.features;

import com.ui_utils.SharedVariables;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;

import java.util.List;

/**
 * Packets held back by "Delay packets". Only used on the client thread.
 */
public class PacketQueue {
    /** True while the user sends packets on purpose: "Send packets" and "Delay packets" are ignored. */
    private static boolean sending = false;

    public static boolean isSending() {
        return sending;
    }

    public static int size() {
        return SharedVariables.delayedUIPackets.size();
    }

    public static void add(Packet<?> packet) {
        SharedVariables.delayedUIPackets.add(packet);
    }

    /**
     * Sends one packet right away, even if packets are blocked or delayed.
     * @return False if there is no server to send it to
     */
    public static boolean sendNow(Packet<?> packet) {
        ClientPlayNetworkHandler handler = MinecraftClient.getInstance().getNetworkHandler();
        if (handler == null || packet == null) return false;

        sending = true;
        try {
            handler.sendPacket(packet);
        } finally {
            sending = false;
        }
        return true;
    }

    /**
     * Sends the whole queue without emptying it.
     * @return How many packets were sent
     */
    public static int sendAll(int times) {
        int sent = 0;
        List<Packet<?>> packets = List.copyOf(SharedVariables.delayedUIPackets);
        for (int i = 0; i < times; i++) {
            for (Packet<?> packet : packets) {
                if (sendNow(packet)) sent++;
            }
        }
        return sent;
    }

    /**
     * Sends the whole queue once, then empties it.
     * @return How many packets were sent
     */
    public static int flush() {
        int sent = sendAll(1);
        clear();
        return sent;
    }

    /**
     * Sends the oldest packet and removes it from the queue.
     * @return False if the queue is empty or if there is no server
     */
    public static boolean sendFirst() {
        if (SharedVariables.delayedUIPackets.isEmpty() || !sendNow(SharedVariables.delayedUIPackets.get(0))) {
            return false;
        }
        SharedVariables.delayedUIPackets.remove(0);
        return true;
    }

    /**
     * Forgets the newest packet without sending it.
     */
    public static boolean removeLast() {
        if (SharedVariables.delayedUIPackets.isEmpty()) return false;
        SharedVariables.delayedUIPackets.remove(size() - 1);
        return true;
    }

    /**
     * @return How many packets were forgotten
     */
    public static int clear() {
        int count = size();
        SharedVariables.delayedUIPackets.clear();
        return count;
    }
}

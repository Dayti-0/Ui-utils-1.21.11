package com.ui_utils.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.ui_utils.SharedVariables;
import com.ui_utils.features.PacketQueue;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ButtonClickC2SPacket;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSignC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public class ClientConnectionMixin {

    // Only the packet is read: the other parameters are not the same before and after 1.21.6
    @Inject(at = @At("HEAD"), method = "sendImmediately", cancellable = true)
    public void sendImmediately(CallbackInfo ci, @Local(argsOnly = true) Packet<?> packet) {
        if (packet instanceof ClickSlotC2SPacket || packet instanceof ButtonClickC2SPacket) {
            if (PacketQueue.isSending()) return;

            if (!SharedVariables.sendUIPackets) {
                ci.cancel();
            } else if (SharedVariables.delayUIPackets) {
                PacketQueue.add(packet);
                ci.cancel();
            }
        } else if (!SharedVariables.shouldEditSign && packet instanceof UpdateSignC2SPacket) {
            SharedVariables.shouldEditSign = true;
            ci.cancel();
        }
    }
}

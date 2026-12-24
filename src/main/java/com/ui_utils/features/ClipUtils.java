package com.ui_utils.features;

import com.ui_utils.MainClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Packet constructors differ between the supported Minecraft versions. Reflection only relies on
 * types: Minecraft names are different outside the development environment.
 */
public class ClipUtils {
    // In recent versions, movement packets also tell if the player touches a wall
    private static final boolean HAS_COLLISION_PARAM = PlayerMoveC2SPacket.OnGroundOnly.class.getConstructors()[0].getParameterCount() == 2;

    private static Packet<?> createVehiclePacket(Entity vehicle) {
        try {
            for (Method method : VehicleMoveC2SPacket.class.getMethods()) {
                if (Modifier.isStatic(method.getModifiers()) && method.getReturnType() == VehicleMoveC2SPacket.class
                        && method.getParameterCount() == 1 && method.getParameterTypes()[0] == Entity.class) {
                    return (Packet<?>) method.invoke(null, vehicle);
                }
            }
            return VehicleMoveC2SPacket.class.getConstructor(Entity.class).newInstance(vehicle);
        } catch (ReflectiveOperationException e) {
            MainClient.LOGGER.error("Failed to create VehicleMoveC2SPacket", e);
            return null;
        }
    }

    private static Packet<?> createOnGroundPacket(boolean onGround, boolean horizontalCollision) {
        try {
            if (HAS_COLLISION_PARAM) {
                return PlayerMoveC2SPacket.OnGroundOnly.class.getConstructor(boolean.class, boolean.class)
                        .newInstance(onGround, horizontalCollision);
            }
            return PlayerMoveC2SPacket.OnGroundOnly.class.getConstructor(boolean.class).newInstance(onGround);
        } catch (ReflectiveOperationException e) {
            MainClient.LOGGER.error("Failed to create PlayerMoveC2SPacket", e);
            return null;
        }
    }

    private static Packet<?> createPositionPacket(double x, double y, double z, boolean onGround, boolean horizontalCollision) {
        try {
            if (HAS_COLLISION_PARAM) {
                return PlayerMoveC2SPacket.PositionAndOnGround.class.getConstructor(
                        double.class, double.class, double.class, boolean.class, boolean.class
                ).newInstance(x, y, z, onGround, horizontalCollision);
            }
            return PlayerMoveC2SPacket.PositionAndOnGround.class.getConstructor(
                    double.class, double.class, double.class, boolean.class
            ).newInstance(x, y, z, onGround);
        } catch (ReflectiveOperationException e) {
            MainClient.LOGGER.error("Failed to create PlayerMoveC2SPacket", e);
            return null;
        }
    }

    public static void vClip(double blocks) {
        clip(blocks, 0, blocks, 0);
    }

    public static void hClip(double blocks) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        double radians = Math.toRadians(mc.player.getYaw());
        clip(blocks, -Math.sin(radians) * blocks, 0, Math.cos(radians) * blocks);
    }

    private static void clip(double blocks, double deltaX, double deltaY, double deltaZ) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.getNetworkHandler() == null) return;

        int packetsRequired = (int) Math.ceil(Math.abs(blocks / 10));
        if (packetsRequired > 20) {
            packetsRequired = 1;
        }

        Entity vehicle = mc.player.getVehicle();
        Entity moved = vehicle != null ? vehicle : mc.player;
        boolean collision = mc.player.horizontalCollision;

        for (int i = 0; i < packetsRequired - 1; i++) {
            send(mc, vehicle != null ? createVehiclePacket(vehicle) : createOnGroundPacket(true, collision));
        }
        moved.setPosition(moved.getX() + deltaX, moved.getY() + deltaY, moved.getZ() + deltaZ);
        send(mc, vehicle != null ? createVehiclePacket(vehicle)
                : createPositionPacket(moved.getX(), moved.getY(), moved.getZ(), true, collision));
    }

    private static void send(MinecraftClient mc, Packet<?> packet) {
        if (packet != null) mc.getNetworkHandler().sendPacket(packet);
    }
}

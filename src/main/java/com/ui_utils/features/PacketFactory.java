package com.ui_utils.features;

import com.ui_utils.MainClient;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

/**
 * Creates packets whose constructor is not the same in every supported Minecraft version.
 * Reflection only relies on types: Minecraft names are different outside the development environment.
 */
public class PacketFactory {
    /** The server accepts a click on this slot but does nothing with it. */
    private static final int NO_SLOT = -1;

    /**
     * @return The packet, or null if this Minecraft version is not supported
     */
    public static ClickSlotC2SPacket createClickSlotPacket(int syncId, int revision, int slot, int button, SlotActionType action) {
        int[] numbers = {syncId, revision, slot, button};
        try {
            for (Constructor<?> constructor : ClickSlotC2SPacket.class.getDeclaredConstructors()) {
                Class<?>[] types = constructor.getParameterTypes();
                if (types.length != 7) continue;

                Object[] args = new Object[types.length];
                int next = 0;
                for (int i = 0; i < types.length; i++) {
                    // Slot and button are a short and a byte since 1.21.5
                    if (types[i] == int.class) args[i] = numbers[next++];
                    else if (types[i] == short.class) args[i] = (short) numbers[next++];
                    else if (types[i] == byte.class) args[i] = (byte) numbers[next++];
                    else if (types[i] == SlotActionType.class) args[i] = action;
                    else if (types[i] == Int2ObjectMap.class) args[i] = new Int2ObjectArrayMap<>();
                    else args[i] = emptyStack(types[i]);
                }
                constructor.setAccessible(true);
                return (ClickSlotC2SPacket) constructor.newInstance(args);
            }
        } catch (ReflectiveOperationException e) {
            MainClient.LOGGER.error("Failed to create ClickSlotC2SPacket", e);
        }
        return null;
    }

    /**
     * Creates a click that changes nothing but has an outdated revision: the server answers
     * with the real content of the inventory.
     */
    public static ClickSlotC2SPacket createResyncPacket(ScreenHandler handler) {
        int outdatedRevision = (handler.getRevision() + 1) & Short.MAX_VALUE;
        return createClickSlotPacket(handler.syncId, outdatedRevision, NO_SLOT, 0, SlotActionType.PICKUP);
    }

    // The cursor is an ItemStack up to 1.21.4, then an ItemStackHash: both have an empty constant
    private static Object emptyStack(Class<?> type) throws ReflectiveOperationException {
        if (type == ItemStack.class) return ItemStack.EMPTY;
        for (Field field : type.getDeclaredFields()) {
            if (field.getType() == type) {
                field.setAccessible(true);
                return field.get(null);
            }
        }
        throw new NoSuchFieldException("No empty value in " + type.getName());
    }
}

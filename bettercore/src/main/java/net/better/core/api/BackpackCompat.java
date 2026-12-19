package net.better.core.api;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.concurrent.atomic.AtomicBoolean;
import net.better.core.BetterCore;
import net.minecraft.world.item.ItemStack;

/**
 * Reflective bridge to Sophisticated Backpacks. Everything is resolved lazily and every
 * failure is swallowed: without the mod, or after an update, the feature simply reports
 * "unsupported" instead of crashing the game or forcing a hard dependency.
 */
public final class BackpackCompat {
    private static final AtomicBoolean INITIALISED = new AtomicBoolean(false);
    private static MethodHandle fromStack;
    private static MethodHandle getInventoryHandler;
    private static MethodHandle size;
    private static MethodHandle getInternalStack;
    private static MethodHandle setStackInSlot;
    private static MethodHandle markChanged;
    private static boolean available;

    private BackpackCompat() {
    }

    public static boolean isBackpack(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        init();
        if (!available) {
            return false;
        }
        return stack.getItem().getClass().getName().startsWith("net.p3pp3rf1y.sophisticatedbackpacks.");
    }

    private static synchronized void init() {
        if (!INITIALISED.compareAndSet(false, true)) {
            return;
        }
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            Class<?> wrapperClass = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper");
            fromStack = lookup.findStatic(wrapperClass, "fromStack",
                    MethodType.methodType(Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper"),
                            ItemStack.class));
            Class<?> wrapperIface = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper");
            Class<?> handlerClass = Class.forName("net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler");
            getInventoryHandler = lookup.findVirtual(wrapperIface, "getInventoryHandler",
                    MethodType.methodType(handlerClass));
            size = lookup.findVirtual(handlerClass, "size", MethodType.methodType(int.class));
            getInternalStack = lookup.findVirtual(handlerClass, "getInternalStack",
                    MethodType.methodType(ItemStack.class, int.class));
            setStackInSlot = lookup.findVirtual(handlerClass, "setStackInSlot",
                    MethodType.methodType(void.class, int.class, ItemStack.class));
            try {
                MethodHandle marker = lookup.findVirtual(wrapperIface, "markBackpackContentsChanged",
                        MethodType.methodType(void.class));
                markChanged = marker;
            } catch (ReflectiveOperationException ignored) {
                markChanged = null;
            }
            available = true;
            BetterCore.LOG.info("BetterCore: Sophisticated Backpacks bridge active");
        } catch (Throwable t) {
            available = false;
            BetterCore.LOG.info("BetterCore: Sophisticated Backpacks not present, backpack binding disabled");
        }
    }

    public static boolean available() {
        init();
        return available;
    }

    public static Object open(ItemStack stack) {
        init();
        if (!available) {
            return null;
        }
        try {
            return (Object) fromStack.invokeWithArguments(stack);
        } catch (Throwable t) {
            return null;
        }
    }

    public static Object handler(Object wrapper) {
        if (wrapper == null || getInventoryHandler == null) {
            return null;
        }
        try {
            return (Object) getInventoryHandler.invokeWithArguments(wrapper);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int slotCount(Object handler) {
        try {
            return (int) size.invokeWithArguments(handler);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static ItemStack getStack(Object handler, int slot) {
        try {
            return (ItemStack) getInternalStack.invokeWithArguments(handler, slot);
        } catch (Throwable t) {
            return ItemStack.EMPTY;
        }
    }

    public static void setStack(Object handler, int slot, ItemStack stack) {
        try {
            setStackInSlot.invokeWithArguments(handler, slot, stack);
        } catch (Throwable ignored) {
            // keep the game running, the transfer simply reports less moved
        }
    }

    public static void markChanged(Object wrapper) {
        if (markChanged == null || wrapper == null) {
            return;
        }
        try {
            markChanged.invokeWithArguments(wrapper);
        } catch (Throwable ignored) {
        }
    }
}

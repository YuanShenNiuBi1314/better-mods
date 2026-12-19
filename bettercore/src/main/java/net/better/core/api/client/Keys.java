package net.better.core.api.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Version boundary for runtime key handling. The Better mods do not register KeyMapping
 * entries; they probe existing bindings and claim a free Ctrl+Shift+letter combo instead.
 *
 * <p>All functions here are client-only for the current (26.3) game version. A port to
 * another version should only have to re-implement this class and BetterChat / BlockRules.</p>
 */
public final class Keys {
    private Keys() {
    }

    /** "CTRL_SHIFT_R" -> GLFW key code of R, or -1 when the combo cannot be parsed. */
    public static int keyOf(String combo) {
        if (combo == null) {
            return -1;
        }
        String trimmed = combo.trim().toUpperCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return -1;
        }
        char last = trimmed.charAt(trimmed.length() - 1);
        if ((last >= 'A' && last <= 'Z') || (last >= '0' && last <= '9')) {
            return last;
        }
        return -1;
    }

    /** "CTRL_SHIFT_R" -> resource name such as "key.keyboard.r". */
    public static String keyNameOf(String combo) {
        int key = keyOf(combo);
        if (key <= 0) {
            return "";
        }
        try {
            return InputConstants.getKey("key.keyboard." + Character.toLowerCase((char) key)).getName();
        } catch (Throwable t) {
            return "";
        }
    }

    public static String pretty(String combo) {
        if (combo == null || combo.isEmpty()) {
            return "未绑定";
        }
        String[] parts = combo.split("_");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            String formatted = part.equals("CTRL") ? "Ctrl" : part.equals("SHIFT") ? "Shift" : part;
            if (i > 0) {
                builder.append('+');
            }
            builder.append(formatted);
        }
        return builder.toString();
    }

    /**
     * True when any existing key mapping already uses the physical key of this combo.
     * Compared by {@link InputConstants.Key#getName()} ("key.keyboard.g"), never by
     * getValue(): in 26.3 those value spaces differ.
     */
    public static boolean occupied(Minecraft minecraft, String combo) {
        if (minecraft == null) {
            return true;
        }
        String wanted = keyNameOf(combo);
        if (wanted.isEmpty()) {
            return false;
        }
        KeyMapping[] mappings = minecraft.options.keyMappings;
        if (mappings == null) {
            return false;
        }
        for (KeyMapping mapping : mappings) {
            if (mapping.getKey() != null && wanted.equalsIgnoreCase(mapping.getKey().getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the saved combo when it is still valid and free, otherwise the first free
     * candidate, otherwise "". Does not save config or send messages.
     */
    public static String claim(Minecraft minecraft, String saved, List<String> candidates) {
        if (saved != null && !saved.isEmpty() && candidates != null && candidates.contains(saved)) {
            int key = keyOf(saved);
            if (key > 0 && !occupied(minecraft, saved)) {
                return saved;
            }
        }
        if (candidates != null) {
            for (String candidate : candidates) {
                int key = keyOf(candidate);
                if (key > 0 && !occupied(minecraft, candidate)) {
                    return candidate;
                }
            }
        }
        return "";
    }

    /** True when the combo's key and every modifier it names (CTRL / SHIFT) are held. */
    public static boolean isDown(String combo) {
        if (combo == null || combo.isEmpty()) {
            return false;
        }
        int key = keyOf(combo);
        if (key <= 0) {
            return false;
        }
        String upper = combo.toUpperCase(Locale.ROOT);
        boolean wantCtrl = upper.contains("CTRL");
        boolean wantShift = upper.contains("SHIFT");
        if (wantCtrl && !controlDown()) {
            return false;
        }
        if (wantShift && !shiftDown()) {
            return false;
        }
        return InputConstants.isKeyDown(key);
    }

    public static boolean controlDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
    }

    public static boolean shiftDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }
}

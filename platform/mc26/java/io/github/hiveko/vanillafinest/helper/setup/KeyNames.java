package io.github.hiveko.vanillafinest.helper.setup;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * {@code {key:<id>}} in the setup texts: the key's current name, in the game's language, read again every
 * time the screen is shown (so a change in Key Binds shows at once).
 * <ul>
 *   <li>a key binding's id ({@code iris.keybind.toggleShaders}): its key, with Multi Key Bindings' modifiers
 *       ("Left Ctrl + F12") and extra keys ("F12 or G") when that mod is installed;</li>
 *   <li>{@code <mod>:<hotkey>} ({@code minihud:inventoryPreview}): a malilib hotkey.</li>
 * </ul>
 * Unbound or unknown: the "not set" text. {@code {a:<id>}} gives the Hungarian article for that name.
 */
public final class KeyNames {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(key|a):([^}]+)}");

    private KeyNames() {}

    /** The text with every {key:…} replaced by the key's name. */
    public static String fill(String text) {
        if (text == null || (!text.contains("{key:") && !text.contains("{a:"))) return text;
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String name = name(m.group(2).trim());
            m.appendReplacement(out, Matcher.quoteReplacement(m.group(1).equals("a") ? hungarianArticle(name) : name));
        }
        m.appendTail(out);
        return out.toString();
    }

    /**
     * {@code {a:<id>}}: the Hungarian article for the key's name, "a" or "az" ("a Home billentyűvel", "az
     * Insert billentyűvel", "az F7 billentyűvel"). "az" before a vowel, and before a single letter or a
     * number that is said with a vowel first (F, L, M, N, R, S, X, Y; 1, 5).
     */
    static String hungarianArticle(String name) {
        String n = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        if (n.isEmpty()) return "a";
        char c = n.charAt(0);
        if ("aáeéiíoóöőuúüű".indexOf(c) >= 0) return "az";
        boolean single = n.length() == 1 || !Character.isLetter(n.charAt(1));
        if (Character.isLetter(c) && single && "flmnrsxy".indexOf(c) >= 0) return "az";
        if (c == '1' || c == '5') return "az"; // egy, öt (also 10-19 and 50-59: tíz… is rare on keys)
        return "a";
    }

    /** The current name of a key binding or malilib hotkey. */
    public static String name(String id) {
        try {
            String name = id.contains(":") ? malilib(id) : keyMapping(id);
            if (name != null && !name.isBlank()) return name;
        } catch (Throwable t) {
            // a mod changed: show "not set" rather than failing the screen
        }
        return SetupTexts.get("key.notset");
    }

    private static String keyMapping(String id) {
        KeyMapping mapping = null;
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) {
            if (k.getName().equals(id)) {
                mapping = k;
                break;
            }
        }
        if (mapping == null) return null;
        List<String> names = new ArrayList<>();
        Component base = mapping.isUnbound() ? null : mapping.getTranslatedKeyMessage();
        if (FabricLoader.getInstance().isModLoaded("multi-key-bindings")) {
            if (base != null) {
                // the bound key itself plus Multi Key Bindings' modifiers, short ("Ctrl + F12"): its own display
                // name already carries the modifiers ("Left Control + F12"), so adding them again doubled them
                List<String> modifiers = Mkb.modifiers(id);
                if (modifiers != null) {
                    List<String> parts = new ArrayList<>(modifiers);
                    parts.add(InputConstants.getKey(mapping.saveString()).getDisplayName().getString());
                    names.add(String.join(" + ", parts));
                } else {
                    names.add(base.getString());
                }
            }
            names.addAll(Mkb.extraKeys(id));
        } else if (base != null) {
            names.add(base.getString());
        }
        return names.isEmpty() ? null : String.join(SetupTexts.get("key.or"), names);
    }

    /** Multi Key Bindings 1.4.1, by reflection (it stays optional). */
    private static final class Mkb {
        private static Method getKeyBindings, isUnbound, getKey, getAllModifiers;

        /**
         * The modifiers Multi Key Bindings holds down for this key binding, as short names ("Ctrl", "Alt",
         * "Shift"; another key by its name), in its order; an empty list for none, null when they can't be read.
         */
        static List<String> modifiers(String action) {
            try {
                if (getAllModifiers == null) {
                    getAllModifiers = Class.forName("us.kenny.ModifierManager").getMethod("getAllModifiers");
                }
                Object all = getAllModifiers.invoke(null);
                List<String> out = new ArrayList<>();
                if (!(all instanceof java.util.Map<?, ?> map) || !(map.get(action) instanceof Collection<?> keys)) return out;
                for (Object k : keys) {
                    if (!(k instanceof InputConstants.Key key)) continue;
                    String name = key.getName();
                    String shortName = name.endsWith(".control") ? "Ctrl" : name.endsWith(".alt") ? "Alt"
                            : name.endsWith(".shift") ? "Shift" : key.getDisplayName().getString();
                    if (!out.contains(shortName)) out.add(shortName);
                }
                return out;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                return null;
            }
        }

        static List<String> extraKeys(String action) {
            List<String> out = new ArrayList<>();
            try {
                if (getKeyBindings == null) {
                    getKeyBindings = Class.forName("us.kenny.MultiKeyBindingManager").getMethod("getKeyBindings", String.class);
                    Class<?> binding = Class.forName("us.kenny.core.MultiKeyBinding");
                    isUnbound = binding.getMethod("isUnbound");
                    getKey = binding.getMethod("getKey");
                }
                Object result = getKeyBindings.invoke(null, action);
                if (result instanceof Collection<?> list) {
                    for (Object b : list) {
                        if ((Boolean) isUnbound.invoke(b)) continue;
                        Object key = getKey.invoke(b);
                        if (key instanceof InputConstants.Key k) out.add(k.getDisplayName().getString());
                    }
                }
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                // no extra keys
            }
            return out;
        }
    }

    /** malilib hotkeys ("minihud:inventoryPreview"), by reflection. */
    private static String malilib(String id) throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("malilib")) return null;
        int colon = id.indexOf(':');
        String mod = id.substring(0, colon).toLowerCase(Locale.ROOT).replace(" ", "");
        String hotkeyName = id.substring(colon + 1);

        Object manager = Class.forName("fi.dy.masa.malilib.event.InputEventHandler").getMethod("getKeybindManager").invoke(null);
        Method getCategories = Class.forName("fi.dy.masa.malilib.hotkeys.IKeybindManager").getMethod("getKeybindCategories");
        Class<?> category = Class.forName("fi.dy.masa.malilib.hotkeys.KeybindCategory");
        Method getModName = category.getMethod("getModName");
        Method getHotkeys = category.getMethod("getHotkeys");
        Method getName = Class.forName("fi.dy.masa.malilib.config.IConfigBase").getMethod("getName");
        Method getKeybind = Class.forName("fi.dy.masa.malilib.hotkeys.IHotkey").getMethod("getKeybind");
        Method getKeys = Class.forName("fi.dy.masa.malilib.hotkeys.IKeybind").getMethod("getKeys");

        for (Object cat : (List<?>) getCategories.invoke(manager)) {
            String modName = String.valueOf(getModName.invoke(cat)).toLowerCase(Locale.ROOT).replace(" ", "");
            if (!modName.equals(mod)) continue;
            for (Object hotkey : (List<?>) getHotkeys.invoke(cat)) {
                if (!hotkeyName.equals(getName.invoke(hotkey))) continue;
                List<?> keys = (List<?>) getKeys.invoke(getKeybind.invoke(hotkey));
                if (keys == null || keys.isEmpty()) return null;
                List<String> names = new ArrayList<>();
                for (Object k : keys) {
                    // malilib keeps the key values Minecraft uses for this version (Compat.keyboard);
                    // mouse buttons as button - 100
                    int code = ((Number) k).intValue();
                    InputConstants.Key key = code < 0
                            ? InputConstants.Type.MOUSE.getOrCreate(code + 100)
                            : Compat.keyboard(code);
                    names.add(key.getDisplayName().getString());
                }
                return String.join(" + ", names);
            }
        }
        return null;
    }
}

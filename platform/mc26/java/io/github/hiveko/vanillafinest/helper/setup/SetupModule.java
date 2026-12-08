package io.github.hiveko.vanillafinest.helper.setup;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.event.Event;

import io.github.hiveko.vanillafinest.helper.HelperSettings;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Setup screen module (26.3): opens the setup screen on the first start (once per instance, recorded as
 * {@value #DONE_KEY} in config/vanilla-finest-helper.properties) and adds a settings icon to the icon row of
 * the title screen (next to Accessibility) and of the pause screen. Mod Menu's Configure button opens it too
 * ({@link ModMenuEntry}).
 */
public class SetupModule implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Helper");
    public static final String DONE_KEY = "setup.done";
    private static final String LANGUAGE_CHECKED_KEY = "setup.language.checked";
    private static final Identifier ICON = Identifier.fromNamespaceAndPath("vanilla-finest-helper", "icon/setup");
    private static final Identifier LATE = Identifier.fromNamespaceAndPath("vanilla-finest-helper", "after_other_mods");
    /** Message keys of Minecraft's own icon buttons on the title and pause screens. */
    private static final java.util.Set<String> BUILT_IN_ICONS = java.util.Set.of(
            "gui.friends.open", "options.language", "options.accessibility",
            "menu.reportBugs", "menu.sendFeedback", "menu.playerReporting");
    private static boolean firstStartChecked;
    private static Screen openOver;
    /** A folder mod's settings screen closed: the folder pointers are checked on the next tick. */
    private static boolean pointersPending;

    @Override
    public void onInitializeClient() {
        Integrations.registerWithEaseGui(SetupScreen.class);
        // the icon is placed after the other mods have added theirs (a phase after the default one)
        ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
        ScreenEvents.AFTER_INIT.register(LATE, (mc, screen, w, h) -> {
            if (screen instanceof TitleScreen || screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
                List<AbstractWidget> row = addIcon(screen);
                flashbackTooltip(screen);
                if (row != null) {
                    row.sort(java.util.Comparator.comparingInt(AbstractWidget::getX));
                    // stretched now and after every tick, as other mods lay the row out again while ticking
                    IconRow.stretch(Screens.getWidgets(screen), row);
                    ScreenEvents.afterTick(screen).register(s -> IconRow.stretch(Screens.getWidgets(s), row));
                }
            }
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof TitleScreen && !firstStartChecked) {
                firstStartChecked = true;
                if (!"true".equals(HelperSettings.get(DONE_KEY, "false").trim())) openOver = screen;
            }
        });
        // folder pointers ({@link Pointers}): at start-up and when a folder mod's own settings screen closes
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> updatePointers());
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (Pointers.watch(screen.getClass().getName())) {
                ScreenEvents.remove(screen).register(s -> pointersPending = true);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!pointersPending) return;
            pointersPending = false;
            updatePointers();
        });
        // opened from the tick after the title screen is shown, not from inside its init
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (openOver == null) return;
            Screen over = openOver;
            openOver = null;
            if (Compat.screen() != over) return;
            addSystemLanguageOnce();
            SetupScreen.open(over);
        });
    }

    static void updatePointers() {
        try {
            SetupTexts.reload();
            Pointers.update();
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Folder pointers not checked ({})", e.toString());
        }
    }

    /**
     * First start, with Language Reload: the language of the computer's keyboard (the first layout that is
     * not English; without one, the computer's own language) is added as a second language when the game has
     * it, so item search works in it too. Menus stay in the first language (English in the packs); the Welcome
     * page says how to switch them.
     */
    private static void addSystemLanguageOnce() {
        if (HelperSettings.has(LANGUAGE_CHECKED_KEY)) return;
        HelperSettings.set(LANGUAGE_CHECKED_KEY, "true");
        if (!Integrations.loaded("languagereload")) return;
        String source = "keyboard";
        String second = Integrations.keyboardLanguage();
        if (second == null) {
            source = "system";
            second = Integrations.systemLanguage();
        }
        if (second == null || second.startsWith("en_")) return;
        List<String> langs = Integrations.languages();
        if (langs.contains(second)) return;
        List<String> extra = new ArrayList<>(langs.subList(1, langs.size()));
        extra.add(0, second);
        if (Integrations.setLanguages(langs.get(0), extra)) {
            HelperSettings.set("setup.language.added", second);
            HelperSettings.set("setup.language.source", source);
            LOGGER.info("Setup screen: {} added as a second language (the computer's {})", second,
                    source.equals("keyboard") ? "keyboard layout" : "language");
        }
    }

    /**
     * Flashback's replay button (an icon in the row with Flashback Settings) has no tooltip of its own; it
     * gets its own text as one ("Open Replays"), like the other icons in the row. Found by class name, so
     * Flashback stays optional.
     */
    private static void flashbackTooltip(Screen screen) {
        try {
            for (AbstractWidget w : Screens.getWidgets(screen)) {
                if (w.getClass().getName().equals("com.moulberry.flashback.screen.FlashbackButton")) {
                    w.setTooltip(net.minecraft.client.gui.components.Tooltip.create(w.getMessage()));
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // no tooltip then
        }
    }

    /**
     * The settings icon, right after Minecraft's own icons in their row (title screen: friends, language,
     * accessibility; pause screen: feedback, bugs, friends, reporting) and before the icons other mods
     * added; the row is then centred again. When the row also holds normal buttons (older layouts, where
     * Accessibility sits next to Quit Game), the icon goes above Accessibility, beside the button over
     * that row (see {@link #aboveAnchor}); when that place is taken, after the last button of the row.
     * Nothing else is moved.
     * Buttons at the same height that stand apart from the row (Flashback's recording buttons beside the
     * pause menu) are not part of it and stay where they are. Returns the row when it holds only icons (it
     * is then stretched between the menu's edges, see {@link IconRow}), otherwise null.
     */
    /** The largest gap, in pixels, between two buttons that still belong to one row. */
    private static final int ROW_GAP = 8;

    /**
     * The buttons standing side by side with the anchor at its height: from the anchor outwards in both
     * directions, as long as the next button is at most {@value #ROW_GAP} pixels away. A button further
     * off at the same height belongs to something else.
     */
    private static List<AbstractWidget> iconRow(List<AbstractWidget> widgets, AbstractWidget anchor) {
        List<AbstractWidget> level = new ArrayList<>();
        for (AbstractWidget w : widgets) if (w.getY() == anchor.getY() && w.getHeight() == 20) level.add(w);
        level.sort(java.util.Comparator.comparingInt(AbstractWidget::getX));
        int at = level.indexOf(anchor);
        if (at < 0) return level;
        int from = at, to = at;
        while (from > 0 && level.get(from).getX() - level.get(from - 1).getRight() <= ROW_GAP) from--;
        while (to < level.size() - 1 && level.get(to + 1).getX() - level.get(to).getRight() <= ROW_GAP) to++;
        return new ArrayList<>(level.subList(from, to + 1));
    }

    /**
     * Older layouts, where the anchor (Accessibility) stands right of Quit Game: the place in the anchor's
     * column beside the nearest button above that ends at the menu's right edge (on the packs' title
     * screens, the Gallery button), as {x, y}; null when the anchor is not right of the menu, there is no
     * such button, or something already stands there.
     */
    private static int[] aboveAnchor(List<AbstractWidget> widgets, List<AbstractWidget> row, AbstractWidget anchor) {
        int menuRight = Integer.MIN_VALUE;
        for (AbstractWidget w : row) if (w.getWidth() > 20) menuRight = Math.max(menuRight, w.getRight());
        if (menuRight == Integer.MIN_VALUE || anchor.getX() < menuRight) return null;
        AbstractWidget beside = null;
        for (AbstractWidget w : widgets) {
            if (!Compat.visible(w) || w.getHeight() != 20 || w.getWidth() <= 20) continue;
            if (w.getY() >= anchor.getY() || Math.abs(w.getRight() - menuRight) > 1) continue;
            if (beside == null || w.getY() > beside.getY()) beside = w;
        }
        if (beside == null) return null;
        int x = anchor.getX(), y = beside.getY();
        for (AbstractWidget w : widgets) {
            if (!Compat.visible(w)) continue;
            if (w.getX() < x + 20 && w.getRight() > x && w.getY() < y + 20 && w.getY() + w.getHeight() > y) return null;
        }
        return new int[] {x, y};
    }

    private static List<AbstractWidget> addIcon(Screen screen) {
        try {
            SetupTexts.reload();
            List<AbstractWidget> widgets = Screens.getWidgets(screen);
            AbstractWidget icon = Compat.iconButton(Component.literal(SetupTexts.format("icon.tooltip")),
                    b -> SetupScreen.open(screen), ICON);

            // the last of Minecraft's own icons decides the row and the place
            AbstractWidget anchor = null;
            for (AbstractWidget w : widgets) {
                if (w.getWidth() != 20 || w.getHeight() != 20) continue;
                if (!(w.getMessage().getContents() instanceof TranslatableContents t) || !BUILT_IN_ICONS.contains(t.getKey())) continue;
                if (anchor == null || w.getY() == anchor.getY() && w.getX() > anchor.getX()) anchor = w;
            }
            if (anchor == null) {
                icon.setPosition(screen.width - 24, 4);
                widgets.add(icon);
                return null;
            }
            int rowY = anchor.getY();
            List<AbstractWidget> row = iconRow(widgets, anchor);
            boolean iconsOnly = row.stream().allMatch(w -> w.getWidth() == 20);
            int ax = anchor.getX();
            if (!iconsOnly) {
                int[] above = aboveAnchor(widgets, row, anchor);
                if (above != null) {
                    icon.setPosition(above[0], above[1]);
                    widgets.add(icon);
                    return null;
                }
                int right = ax + 20;
                for (AbstractWidget w : row) right = Math.max(right, w.getRight());
                icon.setPosition(right + 4 + 20 <= screen.width ? right + 4 : ax - 24, rowY);
                widgets.add(icon);
                return null;
            }
            // make room after the anchor, put the icon there, centre the whole row
            for (AbstractWidget w : row) if (w.getX() > ax) w.setX(w.getX() + 24);
            icon.setPosition(ax + 24, rowY);
            row.add(icon);
            int left = Integer.MAX_VALUE, right = Integer.MIN_VALUE;
            for (AbstractWidget w : row) {
                left = Math.min(left, w.getX());
                right = Math.max(right, w.getRight());
            }
            int shift = (screen.width - (right - left)) / 2 - left;
            for (AbstractWidget w : row) w.setX(w.getX() + shift);
            widgets.add(icon);
            return row;
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Setup screen: no settings icon on {} ({})", screen.getClass().getSimpleName(), e.toString());
            return null;
        }
    }
}

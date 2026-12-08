package io.github.hiveko.vanillafinest.helper.setup;

import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.hiveko.vanillafinest.helper.HelperSettings;
import io.github.hiveko.vanillafinest.helper.guiscale.GuiScale;
import io.github.hiveko.vanillafinest.helper.setup.FolderSetup.Preset;
import io.github.hiveko.vanillafinest.helper.setup.FolderSetup.Row;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * The Vanilla Finest setup screen: one screen for everything the player sets, in five steps (Welcome,
 * Settings, Folders, Look, Ready to play). Opens on the first start, from the settings icon on the title
 * and pause screens, and from Mod Menu's Configure button.
 *
 * <p>Drawn like Options opened from the title screen: panorama, blur, the real Minecraft logo, then a
 * fixed panel (430×262 GUI pixels, centred under the logo) built from Minecraft's own widgets, font and
 * tooltips. When the window is too small the panel shrinks and the step's content scrolls.
 *
 * <p>Minecraft's own controls (languages, mouse, key bindings, graphics API, render distance, GUI scale)
 * apply at once, as in Options. Voxy, the two picture switches (cbbg, Salt's Anti Aliasing), the folders and
 * the look are applied with ✔ on the last step.
 */
public class SetupScreen extends Screen {
    private static final int BULLET_W = 8;
    private static final int PANEL_W = 430, PANEL_H = 262, HEADER = 16, FOOTER = 27, PAD_X = 16, PAD_Y = 7;
    private static final int LOGO_BOTTOM = LogoRenderer.DEFAULT_HEIGHT_OFFSET + LogoRenderer.LOGO_HEIGHT - 7 + 14;
    private static final int STEPS = 5;
    private static final int YELLOW = 0xFFFFFF55, WHITE = 0xFFFFFFFF, HINT = 0xFFC8C8C8, GREY = 0xFFA0A0A0;
    private static final String[] STEP_IDS = {"welcome", "settings", "folders", "look", "ready"};

    private final Screen parent;
    private final LogoRenderer logo = new LogoRenderer(false);
    private int step;

    // choices applied with ✔
    private boolean loaded;
    private Boolean voxyOn;
    private boolean voxyInitial;
    /** Picture without shaders: cbbg ("Smooth Gradients") and Salt's FXAA ("Smooth Edges"); null when absent. */
    private Boolean gradientsOn, edgesOn;
    private boolean gradientsInitial, edgesInitial;
    private final List<Row> rows = new ArrayList<>();
    private final Map<Row, String> folders = new EnumMap<>(Row.class);
    private final Map<Row, String> foldersInitial = new EnumMap<>(Row.class);
    private List<Look.Profile> profiles = List.of();
    private Look.Profile profile, profileInitial;
    private List<Look.Shader> shaders = List.of();
    private String shadersLanguage = "";
    private Look.Shader shader, shaderInitial;
    /** The preview picture now in the texture {@link #PREVIEW} ("picture@WxH"), and whether it could be shown. */
    private String previewKey;
    private boolean previewShown;
    private static final Identifier PREVIEW = Identifier.fromNamespaceAndPath("vanilla-finest-helper", "setup/preview");
    private Markdown welcome;
    /** The height the welcome page needs without scrolling (text, then the languages strip). */
    private int welcomeNeeded;

    // layout of the current step
    private int px, py, pw, ph, cx, cy, cw, ch;
    private int contentNeeded, scroll;
    private final List<AbstractWidget> content = new ArrayList<>();
    private final List<Consumer<GuiGraphicsExtractor>> paints = new ArrayList<>();
    private final List<HoverTip> hoverTips = new ArrayList<>();
    private Dropdown dropdown;
    private List<String> shownLanguages;

    private record HoverTip(int x, int y, int w, int h, List<Component> lines) {
        boolean over(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public SetupScreen(Screen parent) {
        super(Component.literal("Vanilla Finest"));
        this.parent = parent;
    }

    /** Opens the setup screen over the given screen (which it returns to). */
    public static void open(Screen parent) {
        Compat.setScreen(new SetupScreen(parent));
    }

    // ---------------------------------------------------------------- state

    private void loadState() {
        loaded = true;
        if (Integrations.voxyInstalled()) {
            voxyInitial = Integrations.voxyEnabled();
            voxyOn = voxyInitial;
        }
        if (Integrations.Cbbg.available()) {
            gradientsInitial = Integrations.Cbbg.on();
            gradientsOn = gradientsInitial;
        }
        if (Integrations.Salt.available()) {
            edgesInitial = Integrations.Salt.on();
            edgesOn = edgesInitial;
        }
        for (Row row : Row.values()) {
            if (!FolderSetup.available(row)) continue;
            rows.add(row);
            String v = FolderSetup.read(row);
            folders.put(row, v);
            foldersInitial.put(row, v);
        }
        profiles = Look.profiles();
        profile = profileInitial = Look.current(profiles);
        shaders = Look.shaders();
        shadersLanguage = SetupTexts.language();
        shaderInitial = Look.currentShader(shaders);
        shader = shaderInitial != null ? shaderInitial : Look.Shader.NONE;
    }

    /**
     * The shader names and tooltips again, in the language chosen meanwhile (the list is first read when the
     * screen opens, which on an instance's first start is before the player picks a language on the Settings
     * page). The chosen and the initial shader are kept by file.
     */
    private void refreshShaderTexts() {
        Integrations.ShaderFolder.clearCache();
        List<Look.Shader> fresh = Look.shaders();
        shaderInitial = sameFile(fresh, shaderInitial);
        Look.Shader chosen = sameFile(fresh, shader);
        shader = chosen != null ? chosen : Look.Shader.NONE;
        shaders = fresh;
        shadersLanguage = SetupTexts.language();
    }

    private static Look.Shader sameFile(List<Look.Shader> list, Look.Shader s) {
        if (s == null) return null;
        for (Look.Shader x : list) if (x.none() == s.none() && (s.none() || x.file().equals(s.file()))) return x;
        return null;
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        SetupTexts.reload();
        if (!loaded) loadState();
        if (!SetupTexts.language().equals(shadersLanguage)) refreshShaderTexts();
        content.clear();
        paints.clear();
        hoverTips.clear();
        dropdown = null;

        pw = Math.min(PANEL_W, width - 12);
        int space = height - LOGO_BOTTOM;
        ph = Math.max(110, Math.min(PANEL_H, space - 9));
        // When the screen has room, the panel grows so that no page has to scroll. All pages get the same
        // height, so the title and the ◀ ▶ buttons stay in place while paging.
        int room = Math.max(110, space - 9) - ph;
        if (room > 0) {
            int keepStep = step, keepScroll = scroll, grow = 0;
            place(space);
            for (int s : new int[]{0, 1, 2, 4}) {
                step = s;
                scroll = 0;
                buildPage();
                grow = Math.max(grow, (s == 0 ? welcomeNeeded : contentNeeded) - ch);
                clearPage();
            }
            step = keepStep;
            scroll = keepScroll;
            ph += Math.max(0, Math.min(room, grow));
        }
        place(space);
        buildPage();
        int maxScroll = Math.max(0, contentNeeded - ch);
        if (scroll > maxScroll) {
            scroll = maxScroll;
            rebuildWidgets();
            return;
        }
        for (AbstractWidget w : content) {
            Compat.setVisible(w, w.getY() >= cy - 1 && w.getBottom() <= cy + ch + 1);
        }
    }

    private void place(int space) {
        px = (width - pw) / 2;
        py = LOGO_BOTTOM + Math.max(5, (space - ph - 7) / 2);
        if (py + ph > height) py = Math.max(0, height - ph);
        cx = px + PAD_X;
        cw = pw - 2 * PAD_X;
        cy = py + HEADER + PAD_Y;
        ch = py + ph - FOOTER - PAD_Y - cy;
    }

    /** The footer buttons and the current step's content. */
    private void buildPage() {
        // footer: ◀, ▶ / ✔ (the Vanilla Finest logo is drawn between them)
        int fy = py + ph - FOOTER + 4;
        Button back = addRenderableWidget(Button.builder(Component.literal("◀"), b -> go(step - 1))
                .bounds(px + 12, fy, 20, 20).tooltip(Tooltip.create(text("button.back"))).build());
        back.active = step > 0;
        boolean last = step == STEPS - 1;
        addRenderableWidget(Button.builder(last ? Component.literal("✔").withStyle(ChatFormatting.GREEN) : Component.literal("▶"), b -> {
            if (last) applyAndClose();
            else go(step + 1);
        }).bounds(px + pw - 12 - 20, fy, 20, 20).tooltip(Tooltip.create(text(last ? "button.done" : "button.next"))).build());

        contentNeeded = 0;
        switch (step) {
            case 0 -> buildWelcome();
            case 1 -> buildSettings();
            case 2 -> buildFolders();
            case 3 -> buildLook();
            default -> buildReady();
        }
    }

    private void clearPage() {
        clearWidgets();
        content.clear();
        paints.clear();
        hoverTips.clear();
        dropdown = null;
    }

    private void go(int newStep) {
        step = Math.max(0, Math.min(STEPS - 1, newStep));
        scroll = 0;
        rebuildWidgets();
    }

    /** Top of the step's content (moves when the content scrolls). */
    private int top() {
        return cy - scroll;
    }

    private <T extends AbstractWidget> T add(T widget) {
        content.add(addRenderableWidget(widget));
        return widget;
    }

    private Button button(Component label, int x, int y, int w, Button.OnPress onPress) {
        return add(Button.builder(label, onPress).bounds(x, y, w, 20).build());
    }

    private static Component text(String key) {
        return Component.literal(SetupTexts.format(key));
    }

    private List<FormattedCharSequence> wrap(String text, int width) {
        return font.split(Component.literal(text), Math.max(20, width));
    }

    private static int linesHeight(List<FormattedCharSequence> lines) {
        return lines.isEmpty() ? 0 : lines.size() * 10 - 1;
    }

    private void paintLines(List<FormattedCharSequence> lines, int x, int y, int color) {
        paints.add(g -> {
            int ly = y;
            for (FormattedCharSequence l : lines) {
                g.text(font, l, x, ly, color, true);
                ly += 10;
            }
        });
    }

    private void paintBox(int x, int y, int w, int h) {
        paints.add(g -> {
            g.fill(x, y, x + w, y + h, 0x40000000);
            g.outline(x, y, w, h, 0x26FFFFFF);
        });
    }

    /** Positions for stacked elements: extra height is shared out between them (none before or after). */
    private static int[] spread(int top, int available, int[] heights, int minGap) {
        int sum = 0;
        for (int h : heights) sum += h;
        int n = heights.length;
        int gap = n > 1 ? Math.max(minGap, (available - sum) / (n - 1)) : 0;
        int[] ys = new int[n];
        int y = top;
        for (int i = 0; i < n; i++) {
            ys[i] = y;
            y += heights[i] + gap;
        }
        return ys;
    }

    private static int needed(int[] heights, int minGap) {
        int sum = 0;
        for (int h : heights) sum += h;
        return sum + Math.max(0, heights.length - 1) * minGap;
    }

    // ---------------------------------------------------------------- 1. Welcome

    private static final java.util.regex.Pattern MOD_TAG =
            java.util.regex.Pattern.compile("^(\\s*(?:>\\s*)?(?:[-*]\\s+)?)\\{mod:([^}]+)}\\s*");

    /**
     * Lines of the welcome text that start with {mod:id} (after "> " and "- ", if any) are kept only when that mod
     * is loaded; {mod:a|b} keeps the line when one of them is. The tag itself is removed.
     */
    private static String onlyLoadedMods(String text) {
        StringBuilder out = new StringBuilder();
        boolean first = true;
        for (String line : text.split("\n", -1)) {
            java.util.regex.Matcher m = MOD_TAG.matcher(line);
            if (m.find()) {
                boolean loaded = false;
                for (String id : m.group(2).split("\\|")) {
                    if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id.strip())) loaded = true;
                }
                if (!loaded) continue;
                line = m.group(1) + line.substring(m.end());
            }
            if (!first) out.append('\n');
            out.append(line);
            first = false;
        }
        return out.toString();
    }

    private void buildWelcome() {
        // the modpack's links: a line of text links at the end of the welcome text
        List<String> links = new ArrayList<>();
        for (JsonElement e : SetupTexts.array("welcome.links")) {
            if (!e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            if (!o.has("label") || !o.has("url")) continue;
            String label = o.get("label").getAsString().replace("[", "").replace("]", "");
            String url = o.get("url").getAsString();
            try {
                URI.create(url);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            links.add("[" + label + "](" + url + ")");
        }
        String text = onlyLoadedMods(SetupTexts.welcome());
        if (!links.isEmpty()) text = text.stripTrailing() + "\n\n" + String.join("  ·  ", links);

        // the languages, under the text
        List<String> langs = Integrations.languages();
        shownLanguages = langs;
        int buttonW = Math.min(110, cw / 3);
        List<FormattedCharSequence> hint = wrap(languagesText(langs), cw - buttonW - 8);
        int stripH = Math.max(20, linesHeight(hint));
        int stripY = cy + ch - stripH;

        welcome = new Markdown(font, text);
        welcome.setArea(cx, cy, cw, Math.max(30, ch - stripH - 6));
        welcomeNeeded = welcome.fullHeight() + stripH + 6;
        contentNeeded = ch;

        Button languages = button(text("settings.languages"), cx, stripY + (stripH - 20) / 2, buttonW,
                btn -> Compat.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())));
        languages.setTooltip(Tooltip.create(text("settings.languages.tooltip")));
        paintLines(hint, cx + buttonW + 8, stripY + (stripH - linesHeight(hint)) / 2, HINT);
    }

    // ---------------------------------------------------------------- 2. Settings

    private void buildSettings() {
        int innerX = cx + 7, innerW = cw - 14;
        int colW = (innerW - 8) / 2;
        int col2 = innerX + colW + 8;
        final int row = 20, gap = 4, afterText = 3, beforePicture = 6, pad = 8;

        // The two numbers in the Graphics text come from the settings: Voxy's distance from Voxy's own setting,
        // the game's from the render distance option (16 when Voxy is switched on here, which ✔ then sets).
        Integer voxyChunks = Integrations.voxyViewChunks();
        int gameChunks = gameRenderDistance();
        String hint2 = voxyOn == null ? SetupTexts.format("settings.graphics.hint.novoxy")
                : SetupTexts.format("settings.graphics.hint", voxyChunks != null ? voxyChunks : "?", gameChunks);
        // Each box's title starts its text, in yellow ("Graphics: Vulkan is faster…"), to save a line.
        List<FormattedCharSequence> hintLines2 = wrap(titled("settings.section.graphics", hint2), innerW);
        boolean picture = gradientsOn != null || edgesOn != null;
        List<FormattedCharSequence> pictureLines = picture ? wrap(SetupTexts.format("settings.picture.hint"), innerW) : List.of();

        // Box A: the title with the keyboard map hint (when Keycaps is there), then mouse sensitivity and the keys.
        boolean keycaps = Integrations.keycaps();
        List<FormattedCharSequence> linesA = wrap(keycaps ? titled("settings.section.controls", SetupTexts.format("settings.keymap.hint"))
                : titled("settings.section.controls", ""), innerW);

        // Box A is as tall as its content; Graphics takes the rest. Each box's content is centred in it.
        int contentA = linesHeight(linesA) + afterText + row;
        int pictureH = picture ? beforePicture + linesHeight(pictureLines) + afterText + row : 0;
        int contentB = linesHeight(hintLines2) + afterText + 2 * row + gap + pictureH;
        int boxA = contentA + 2 * pad;
        int boxB = Math.max(contentB + 2 * pad, ch - 6 - boxA);
        contentNeeded = boxA + 6 + boxB;

        // box A: Controls
        int ya = top();
        paintBox(cx, ya, cw, boxA);
        int y = ya + (boxA - contentA) / 2;
        paintLines(linesA, innerX, y, HINT);
        y += linesHeight(linesA) + afterText;
        add(new SensitivitySlider(innerX, y, colW));
        if (keycaps) {
            button(text("settings.keymap"), col2, y, colW, btn -> Integrations.openKeycaps(this))
                    .setTooltip(Tooltip.create(text("settings.keymap.tooltip")));
        } else {
            String keyProfile = Integrations.keyProfile();
            Component keysLabel = keyProfile != null
                    ? Component.literal(SetupTexts.format("settings.keybinds", keyProfile))
                    : text("settings.keybinds.plain");
            button(keysLabel, col2, y, colW, btn -> Compat.setScreen(new KeyBindsScreen(this, minecraft.options)));
        }

        // box B: Graphics, the text first so it is read before the buttons
        int yb = top() + boxA + 6;
        paintBox(cx, yb, cw, boxB);
        y = yb + (boxB - contentB) / 2;
        paintLines(hintLines2, innerX, y, HINT);
        y += linesHeight(hintLines2) + afterText;
        add(Compat.graphicsApiButton(minecraft.options, innerX, y, colW));
        boolean vulkan = Integrations.runningOnVulkan();
        if (voxyOn != null) {
            Button voxy = button(Component.literal(SetupTexts.format("settings.voxy", SetupTexts.get(voxyOn ? "on" : "off"))),
                    col2, y, colW, btn -> {
                        voxyOn = !voxyOn;
                        rebuildWidgets();
                    });
            voxy.active = !vulkan;
            voxy.setTooltip(Tooltip.create(text(vulkan ? "settings.voxy.vulkan" : "settings.voxy.tooltip")));
        } else {
            Button voxy = button(text("settings.voxy.missing"), col2, y, colW, btn -> {});
            voxy.active = false;
        }
        y += row + gap;
        add(new GuiScaleSlider(innerX, y, colW));
        if (voxyOn != null && voxyOn && !vulkan) {
            LockedRenderDistance rd = add(new LockedRenderDistance(col2, y, colW, gameChunks));
            rd.setTooltip(Tooltip.create(Component.literal(SetupTexts.format("settings.renderdistance.locked",
                    voxyChunks != null ? voxyChunks : "?", gameChunks))));
        } else {
            add(minecraft.options.renderDistance().createButton(minecraft.options, col2, y, colW));
        }
        if (!picture) return;

        // Picture without shaders: cbbg and Salt's FXAA, applied with ✔ like Voxy. A missing one leaves its place empty.
        y += row + beforePicture;
        paintLines(pictureLines, innerX, y, HINT);
        y += linesHeight(pictureLines) + afterText;
        if (gradientsOn != null) {
            button(Component.literal(SetupTexts.format("settings.gradients", SetupTexts.get(gradientsOn ? "on" : "off"))),
                    innerX, y, colW, btn -> {
                        gradientsOn = !gradientsOn;
                        rebuildWidgets();
                    }).setTooltip(Tooltip.create(text("settings.gradients.tooltip")));
        }
        if (edgesOn != null) {
            button(Component.literal(SetupTexts.format("settings.edges", SetupTexts.get(edgesOn ? "on" : "off"))),
                    col2, y, colW, btn -> {
                        edgesOn = !edgesOn;
                        rebuildWidgets();
                    }).setTooltip(Tooltip.create(text("settings.edges.tooltip")));
        }
    }

    /** A box's title in yellow, then its text in the hint colour on the same line ("Graphics: …"). */
    private static String titled(String titleKey, String text) {
        String title = SetupTexts.format(titleKey);
        return text.isEmpty() ? "§e" + title : "§e" + title + ":§r " + text;
    }

    /**
     * The game's own render distance as the page shows it: the option's value, or 16 when Voxy is switched on
     * on this screen (✔ then sets 16, the distance Voxy is made for). With Voxy already on, the player's own
     * value stays and is only shown.
     */
    private int gameRenderDistance() {
        if (voxyOn != null && voxyOn && !voxyInitial) return LockedRenderDistance.WITH_VOXY;
        return minecraft.options.renderDistance().get();
    }

    /**
     * The chosen languages next to the Languages button: the menu language and, with Language Reload, the
     * others that inventory search also uses, with "stone" in each of them as the example, read from that
     * language's own file ("Stein" for German). When the second language was added on the first start, it
     * says why (the computer's keyboard or language).
     */
    private String languagesText(List<String> langs) {
        String main = Integrations.languageName(langs.get(0), true);
        if (!Integrations.loaded("languagereload")) return SetupTexts.format("welcome.languages.single", main);
        if (langs.size() == 1) return SetupTexts.format("welcome.languages.one", main);
        List<String> extra = new ArrayList<>();
        for (int i = 1; i < langs.size(); i++) extra.add(Integrations.languageName(langs.get(i), false));
        List<String> words = new ArrayList<>();
        for (String code : langs) {
            String w = Integrations.translationIn(code, "block.minecraft.stone");
            if (w != null && !w.isBlank()) {
                String quoted = SetupTexts.format("welcome.languages.word", w);
                if (!words.contains(quoted)) words.add(quoted);
            }
        }
        String text = SetupTexts.format("welcome.languages.more", main, String.join(", ", extra), String.join(", ", words));
        String added = HelperSettings.get("setup.language.added", "");
        if (!added.isEmpty() && langs.indexOf(added) > 0) {
            String why = "keyboard".equals(HelperSettings.get("setup.language.source", "system"))
                    ? "welcome.languages.added.keyboard" : "welcome.languages.added.system";
            text += " " + SetupTexts.format(why, Integrations.languageName(added, false));
        }
        return text;
    }

    /** Back from the language screen: the languages may change a moment later, so the step is redrawn then. */
    @Override
    public void tick() {
        super.tick();
        if (step == 0 && shownLanguages != null && !shownLanguages.equals(Integrations.languages())) rebuildWidgets();
    }

    /**
     * The render distance slider while Voxy is on: Minecraft's slider, greyed out at the game's distance (Voxy
     * draws the land beyond it), with Minecraft's own label. Not changed here: with Voxy the pack recommends 16.
     */
    private static final class LockedRenderDistance extends AbstractSliderButton {
        static final int WITH_VOXY = 16;
        private final int chunks;

        LockedRenderDistance(int x, int y, int w, int chunks) {
            super(x, y, w, 20, Component.empty(), Compat.renderDistancePosition(net.minecraft.client.Minecraft.getInstance().options, chunks));
            this.chunks = chunks;
            active = false;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(net.minecraft.client.Options.genericValueLabel(Component.translatable("options.renderDistance"),
                    Component.translatable("options.chunks", chunks)));
        }

        @Override
        protected void applyValue() {
            // fixed while Voxy is on
        }
    }

    /**
     * Minecraft's mouse sensitivity, labelled "Mouse Sensitivity" (Minecraft's own slider just says
     * "Sensitivity"). Same values and steps as Options: 0–200%, with Minecraft's names for the two ends.
     */
    private final class SensitivitySlider extends AbstractSliderButton {
        SensitivitySlider(int x, int y, int w) {
            super(x, y, w, 20, Component.empty(), minecraft.options.sensitivity().get());
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            Component v;
            if (value <= 0.0) v = Component.translatable("options.sensitivity.min");
            else if (value >= 1.0) v = Component.translatable("options.sensitivity.max");
            else v = Component.literal((int) (value * 200.0) + "%");
            setMessage(Component.literal(SetupTexts.format("settings.mouse", v.getString())));
        }

        @Override
        protected void applyValue() {
            minecraft.options.sensitivity().set(value);
        }
    }

    /** GUI scale: far left Automatic (N), then 1 … the biggest scale that fits; applied on release. */
    private final class GuiScaleSlider extends AbstractSliderButton {
        private final int max;
        private boolean dragging;
        private int applied;

        GuiScaleSlider(int x, int y, int w) {
            super(x, y, w, 20, Component.empty(), 0);
            max = GuiScale.maxScale();
            int current = GuiScale.automatic() ? 0 : Math.min(max, minecraft.options.guiScale().get());
            applied = current;
            value = max <= 0 ? 0 : current / (double) max;
            updateMessage();
            setTooltip(Tooltip.create(text("settings.guiscale.tooltip")));
        }

        private int position() {
            return (int) Math.round(value * max);
        }

        @Override
        protected void updateMessage() {
            int p = position();
            String v = p == 0 ? SetupTexts.format("settings.guiscale.auto", GuiScale.automaticScaleNow()) : String.valueOf(p);
            setMessage(Component.literal(SetupTexts.format("settings.guiscale", v)));
        }

        @Override
        protected void applyValue() {
            if (!dragging) commit();
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            dragging = true;
            super.onClick(event, doubleClick);
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            super.onRelease(event);
            dragging = false;
            commit();
        }

        private void commit() {
            int p = position();
            if (p == applied) return;
            applied = p;
            GuiScale.choose(p); // resizes the GUI, which builds this screen again
        }
    }

    /**
     * A folders text with {files}, {Files} and {a:files} / {A:files} (the Hungarian article) filled in: the kinds
     * of files the installed folder mods save ("screenshots, Litematica schematics and Axiom blueprints").
     */
    private String withFiles(String key) {
        String text = SetupTexts.get(key);
        if (text.contains("files}") || text.contains("Files}")) {
            List<String> names = new ArrayList<>();
            for (Row row : rows) names.add(SetupTexts.get("folders.files." + row.textKey));
            String list = names.isEmpty() ? SetupTexts.get("folders.files.any")
                    : names.size() == 1 ? names.get(0)
                    : String.join(", ", names.subList(0, names.size() - 1)) + SetupTexts.get("folders.files.and") + names.get(names.size() - 1);
            String article = KeyNames.hungarianArticle(list);
            text = text.replace("{files}", list).replace("{Files}", capitalized(list))
                    .replace("{a:files}", article).replace("{A:files}", capitalized(article));
        }
        return KeyNames.fill(text);
    }

    private static String capitalized(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
    }

    // ---------------------------------------------------------------- 3. Folders

    private void buildFolders() {
        Preset preset = FolderSetup.matching(folders, rows);
        boolean oneDrive = false;
        for (Row row : rows) oneDrive |= FolderSetup.inOneDrive(FolderSetup.effective(row, folders.get(row)));

        // "Good to know" is a bulleted list, like the news box on the welcome page
        int innerW = cw - 14 - BULLET_W;
        List<List<FormattedCharSequence>> hints = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            String key = "folders.hint." + i;
            if (SetupTexts.has(key)) hints.add(wrap(SetupTexts.format(key), innerW));
        }
        // keeping worlds in the launcher's folder needs One World Folder's button next to Singleplayer
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("oneworldfolder") && SetupTexts.has("folders.hint.worlds")) {
            hints.add(wrap(SetupTexts.format("folders.hint.worlds"), innerW));
        }
        if (oneDrive) hints.add(wrap(SetupTexts.format("folders.onedrive"), innerW));
        int boxContent = 9;
        for (List<FormattedCharSequence> h : hints) boxContent += 2 + linesHeight(h);
        int boxNeed = boxContent + 8;
        int rowsH = rows.isEmpty() ? 9 : rows.size() * 20 + (rows.size() - 1);

        int[] parts = {20, boxNeed, rowsH};
        int need = needed(parts, 5);
        int boxH = boxNeed + Math.max(0, ch - need);
        contentNeeded = need + (boxH - boxNeed);
        int y = top();

        // presets
        Preset[] presets = Preset.values();
        int bw = (cw - 3 * 6) / 4;
        for (int i = 0; i < presets.length; i++) {
            Preset p = presets[i];
            MutableComponent label = Component.literal(SetupTexts.format("folders.preset." + p.name().toLowerCase(java.util.Locale.ROOT)));
            if (p == preset) label = label.withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE);
            Button b = button(label, cx + i * (bw + 6), y, bw, btn -> {
                for (Row row : rows) folders.put(row, FolderSetup.target(p, row));
                rebuildWidgets();
            });
            b.active = p == Preset.MODPACK || FolderSetup.base(p) != null;
            b.setTooltip(Tooltip.create(Component.literal(withFiles("folders.preset." + p.name().toLowerCase(java.util.Locale.ROOT) + ".tooltip"))));
        }
        y += 20 + 5;

        // Good to know
        paintBox(cx, y, cw, boxH);
        int[] heights = new int[hints.size() + 1];
        heights[0] = 9;
        for (int i = 0; i < hints.size(); i++) heights[i + 1] = linesHeight(hints.get(i));
        int innerTop = y + 4 + Math.max(0, (boxH - boxNeed) / 2);
        int[] hy = spread(innerTop, boxContent, heights, 2);
        paintLines(List.of(text("folders.box.title").getVisualOrderText()), cx + 7, hy[0], YELLOW);
        for (int i = 0; i < hints.size(); i++) {
            boolean od = oneDrive && i == hints.size() - 1;
            int color = od ? YELLOW : HINT, by = hy[i + 1];
            paints.add(g -> g.text(font, "•", cx + 8, by, color, true));
            paintLines(hints.get(i), cx + 7 + BULLET_W, by, color);
        }
        y += boxH + 5;

        // one row per folder
        if (rows.isEmpty()) {
            int ny = y;
            paints.add(g -> g.text(font, SetupTexts.format("folders.none"), cx, ny, GREY, true));
            return;
        }
        int nameW = Math.min(120, cw / 3);
        int changeW = Math.max(50, font.width(SetupTexts.format("folders.change")) + 12);
        for (Row row : rows) {
            int ry = y;
            String name = SetupTexts.format("folders.row." + row.textKey);
            Path path = FolderSetup.effective(row, folders.get(row));
            String pathText = cutLeft(path.toString(), cw - nameW - changeW - 8);
            boolean changed = !Objects.equals(folders.get(row), foldersInitial.get(row));
            paints.add(g -> {
                g.text(font, font.plainSubstrByWidth(name, nameW - 4), cx, ry + 6, changed ? YELLOW : WHITE, true);
                g.text(font, pathText, cx + nameW, ry + 6, HINT, true);
            });
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(name).withStyle(ChatFormatting.WHITE));
            tip.add(Component.literal(path.toString()).withStyle(ChatFormatting.GRAY));
            if (FolderSetup.needsRestart(row)) tip.add(text("folders.restart").copy().withStyle(ChatFormatting.YELLOW));
            hoverTips.add(new HoverTip(cx, ry, cw - changeW - 4, 20, tip));
            Button change = button(text("folders.change"), cx + cw - changeW, ry, changeW, btn ->
                    FolderSetup.choose(path, chosen -> {
                        String v = FolderSetup.same(chosen, FolderSetup.effective(row, "")) ? "" : chosen.toString();
                        folders.put(row, v);
                        if (Compat.screen() == this) rebuildWidgets();
                    }));
            if (SetupTexts.has("folders.change.tooltip")) change.setTooltip(Tooltip.create(text("folders.change.tooltip")));
            y += 21;
        }
    }

    /** Cuts a path from the left ("…\Vanilla Finest 26.3\screenshots") to fit the width. */
    private String cutLeft(String s, int width) {
        if (font.width(s) <= width) return s;
        String dots = "…";
        int start = 0;
        while (start < s.length() && font.width(dots + s.substring(start)) > width) start++;
        return dots + s.substring(start);
    }

    // ---------------------------------------------------------------- 4. Look

    private void buildLook() {
        contentNeeded = ch;
        int colW = (cw - 6) / 2;
        if (profile == null) {
            List<FormattedCharSequence> lines = wrap(SetupTexts.format("look.noprofiles"), cw);
            paintLines(lines, cx, cy, HINT);
            return;
        }
        boolean vulkan = Integrations.runningOnVulkan();
        boolean iris = Integrations.Iris.installed();
        Button pb = button(Component.literal(SetupTexts.format("look.profile", profile.name()) + "  ▾"), cx, cy, colW,
                btn -> openProfiles(cx, cy + 21, colW));
        pb.setTooltip(Tooltip.create(text("look.profile.tooltip")));
        int sx = cx + colW + 6;
        Button sb = button(Component.literal(SetupTexts.format("look.shaders", shaderName(shader) + "§r") + "  ▾"),
                sx, cy, colW, btn -> openShaders(sx + colW, cy + 21, colW));
        sb.active = iris && !vulkan;
        if (!sb.active) sb.setTooltip(Tooltip.create(text(vulkan ? "look.shaders.vulkan" : "look.shaders.missing")));
        else if (!shaderTip(shader).isEmpty()) sb.setTooltip(Tooltip.create(Component.literal(shaderTip(shader))));

        // preview: 16:9, as big as fits under the buttons
        int areaTop = cy + 26, areaH = ch - 26;
        int prevH = Math.min(areaH, cw * 9 / 16);
        int prevW = prevH * 16 / 9;
        int prevX = cx + (cw - prevW) / 2, prevY = areaTop + (areaH - prevH) / 2;
        // the picture from the pack's previews.zip, one texture pixel per screen pixel
        int scale = (int) Math.round((double) minecraft.getWindow().getGuiScale());
        int pixW = prevW * scale, pixH = prevH * scale;
        String picture = Previews.find(profile.id(), shader == null ? "" : shader.file());
        if (picture != null && showPreview(picture, pixW, pixH)) {
            paints.add(g -> {
                Compat.blit(g, PREVIEW, prevX, prevY, 0.0F, 0.0F, prevW, prevH, pixW, pixH, pixW, pixH);
                g.outline(prevX - 1, prevY - 1, prevW + 2, prevH + 2, 0x59FFFFFF);
            });
            hoverTips.add(new HoverTip(prevX, prevY, prevW, prevH, profileTooltip(profile)));
            return;
        }
        String title = SetupTexts.format("look.preview");
        String combo = profile.name() + " + " + plainShaderName(shader);
        String soon = SetupTexts.format("look.preview.soon");
        paints.add(g -> {
            g.fill(prevX, prevY, prevX + prevW, prevY + prevH, 0xFF000000);
            g.fill(prevX + 1, prevY + 1, prevX + prevW - 1, prevY + prevH - 1, 0xFF263626);
            g.outline(prevX - 1, prevY - 1, prevW + 2, prevH + 2, 0x59FFFFFF);
            int mid = prevY + prevH / 2;
            g.centeredText(font, title, prevX + prevW / 2, mid - 15, HINT);
            g.centeredText(font, combo, prevX + prevW / 2, mid - 4, WHITE);
            g.centeredText(font, soon, prevX + prevW / 2, mid + 9, GREY);
        });
        hoverTips.add(new HoverTip(prevX, prevY, prevW, prevH, profileTooltip(profile)));
    }

    private void openProfiles(int x, int y, int w) {
        List<Dropdown.Item> items = new ArrayList<>();
        for (Look.Profile p : profiles) {
            items.add(new Dropdown.Item(p.name(), profileTooltip(p), p == profile, () -> {
                profile = p;
                rebuildWidgets();
            }));
        }
        dropdown = new Dropdown(x, y, w, items);
    }

    /**
     * The shader list under its button, right-aligned to it and as wide as the longest name needs: the
     * order, colours and tooltips come from Iris Shader Folder (see {@link Look#shaders()}).
     */
    private void openShaders(int right, int y, int minW) {
        List<Dropdown.Item> items = new ArrayList<>();
        int w = minW;
        for (Look.Shader s : shaders) {
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(shaderName(s)).withStyle(ChatFormatting.WHITE));
            for (String line : shaderTip(s).split("\n")) {
                if (line.isBlank()) continue;
                for (FormattedCharSequence l : wrap(line.strip(), 220)) tip.add(toComponent(l).withStyle(ChatFormatting.GRAY));
            }
            items.add(new Dropdown.Item(shaderName(s), tip, s.equals(shader), () -> {
                shader = s;
                rebuildWidgets();
            }));
            w = Math.max(w, font.width(shaderName(s)) + Dropdown.PADDING);
        }
        w = Math.min(w, right - px - 4);
        dropdown = new Dropdown(right - w, y, w, items);
    }

    /** The shader's tooltip text: Iris Shader Folder's (the pack's own description and the pack's text). */
    private static String shaderTip(Look.Shader s) {
        if (s == null || s.none()) return SetupTexts.has("shader.none.desc") ? SetupTexts.format("shader.none.desc") : "";
        return s.tooltip();
    }

    private List<Component> profileTooltip(Look.Profile p) {
        List<Component> tip = new ArrayList<>();
        tip.add(Component.literal(p.name()).withStyle(ChatFormatting.WHITE));
        for (String line : SetupTexts.profileDescription(p.description()).split("\n")) {
            if (line.isBlank()) continue;
            for (FormattedCharSequence l : wrap(line.strip(), 240)) tip.add(toComponent(l).withStyle(ChatFormatting.GRAY));
        }
        return tip;
    }

    private static MutableComponent toComponent(FormattedCharSequence seq) {
        StringBuilder sb = new StringBuilder();
        seq.accept((pos, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
        });
        return Component.literal(sb.toString());
    }

    /** The shader's name as Iris's list shows it, with Iris Shader Folder's colours (§ codes). */
    private static String shaderName(Look.Shader s) {
        if (s == null || s.none()) return SetupTexts.format("shader.none");
        return s.name();
    }

    private static String plainShaderName(Look.Shader s) {
        String plain = ChatFormatting.stripFormatting(shaderName(s));
        return plain != null ? plain : "";
    }

    // ---------------------------------------------------------------- 5. Ready to play

    private void buildReady() {
        List<String[]> lines = new ArrayList<>();
        List<String> langs = Integrations.languages();
        String main = Integrations.languageName(langs.get(0), true);
        if (langs.size() > 1) {
            List<String> extra = new ArrayList<>();
            for (int i = 1; i < langs.size(); i++) extra.add(Integrations.languageName(langs.get(i), false));
            lines.add(new String[]{"ready.languages", SetupTexts.format("ready.languages.more", main, String.join(", ", extra))});
        } else {
            lines.add(new String[]{"ready.languages", main});
        }
        lines.add(new String[]{"ready.mouse", (int) (minecraft.options.sensitivity().get() * 200.0) + "%"});
        String keyProfile = Integrations.keyProfile();
        lines.add(new String[]{"ready.keybinds", keyProfile != null ? SetupTexts.format("ready.keybinds.profile", keyProfile)
                : SetupTexts.format("ready.keybinds.default")});
        String api = Compat.graphicsApiName(minecraft.options);
        String voxy = voxyOn == null ? SetupTexts.format("ready.voxy.missing")
                : SetupTexts.format(voxyOn ? "ready.voxy.on" : "ready.voxy.off");
        int rd = gameRenderDistance();
        lines.add(new String[]{"ready.graphics", SetupTexts.format("ready.graphics.value", api, voxy, rd)});
        if (gradientsOn != null || edgesOn != null) {
            List<String> parts = new ArrayList<>();
            if (gradientsOn != null) parts.add(SetupTexts.format(gradientsOn ? "ready.gradients.on" : "ready.gradients.off"));
            if (edgesOn != null) parts.add(SetupTexts.format(edgesOn ? "ready.edges.on" : "ready.edges.off"));
            lines.add(new String[]{"ready.picture", String.join(" · ", parts)});
        }
        lines.add(new String[]{"ready.guiscale", GuiScale.automatic()
                ? SetupTexts.format("ready.guiscale.auto", GuiScale.automaticScaleNow())
                : String.valueOf(minecraft.options.guiScale().get())});
        if (!rows.isEmpty()) {
            Preset preset = FolderSetup.matching(folders, rows);
            lines.add(new String[]{"ready.folders", SetupTexts.format(preset == null ? "ready.folders.mixed"
                    : "ready.folders." + preset.name().toLowerCase(java.util.Locale.ROOT))});
        }
        if (profile != null) {
            lines.add(new String[]{"ready.look", SetupTexts.format("ready.look.value", profile.name(), plainShaderName(shader))});
        }

        int keyW = 0;
        for (String[] l : lines) keyW = Math.max(keyW, font.width(SetupTexts.format(l[0])));
        keyW = Math.min(keyW + 10, cw / 3);
        int valueW = cw - 28 - keyW;
        List<List<FormattedCharSequence>> values = new ArrayList<>();
        int rowsNeed = 0;
        for (String[] l : lines) {
            List<FormattedCharSequence> v = wrap(l[1], valueW);
            values.add(v);
            rowsNeed += linesHeight(v) + 3;
        }
        List<FormattedCharSequence> hint = wrap(SetupTexts.format("ready.hint"), cw);
        int hintH = linesHeight(hint);
        int boxNeed = 9 + 4 + rowsNeed + 10;
        int boxH = Math.max(boxNeed, ch - hintH - 6);
        contentNeeded = boxH + 6 + hintH;

        int y = top();
        paintBox(cx, y, cw, boxH);
        int[] heights = new int[lines.size() + 1];
        heights[0] = 9;
        for (int i = 0; i < lines.size(); i++) heights[i + 1] = linesHeight(values.get(i));
        int[] ys = spread(y + 5, boxH - 10, heights, 3);
        paintLines(List.of(text("ready.box.title").getVisualOrderText()), cx + 12, ys[0], YELLOW);
        int fKeyW = keyW;
        for (int i = 0; i < lines.size(); i++) {
            int ly = ys[i + 1];
            String key = SetupTexts.format(lines.get(i)[0]);
            List<FormattedCharSequence> v = values.get(i);
            paints.add(g -> g.text(font, key, cx + 12, ly, HINT, true));
            paintLines(v, cx + 12 + fKeyW, ly, WHITE);
        }
        paintLines(hint, cx, y + boxH + 6, HINT);
    }

    // ---------------------------------------------------------------- apply

    private void applyAndClose() {
        if (voxyOn != null && voxyOn != voxyInitial) Integrations.setVoxyEnabled(voxyOn);
        // Switching Voxy on here sets the game's distance Voxy is made for; with Voxy already on, the player's stays.
        if (voxyOn != null && voxyOn && !voxyInitial && !Integrations.runningOnVulkan()) {
            minecraft.options.renderDistance().set(LockedRenderDistance.WITH_VOXY);
        }
        if (gradientsOn != null && gradientsOn != gradientsInitial) Integrations.Cbbg.set(gradientsOn);
        if (edgesOn != null && edgesOn != edgesInitial) Integrations.Salt.set(edgesOn);
        for (Row row : rows) {
            if (!Objects.equals(folders.get(row), foldersInitial.get(row))) FolderSetup.write(row, folders.get(row));
        }
        SetupModule.updatePointers();
        boolean shaderChanged = shader != null && !shader.equals(shaderInitial)
                && Integrations.Iris.installed() && !Integrations.runningOnVulkan();
        boolean profileChanged = profile != null && !profile.equals(profileInitial);
        minecraft.options.save();
        HelperSettings.set(SetupModule.DONE_KEY, "true");
        Compat.setScreen(parent);
        if (shaderChanged) Integrations.Iris.apply(shader.file());
        if (profileChanged) Look.applyProfile(profile);
    }

    /** Puts the picture into the texture {@link #PREVIEW} unless it is there already; false if it can't be read. */
    private boolean showPreview(String picture, int pixW, int pixH) {
        String key = picture + "@" + pixW + "x" + pixH;
        if (key.equals(previewKey)) return previewShown;
        int[] argb = Previews.pixels(picture, pixW, pixH);
        previewKey = key;
        previewShown = argb != null;
        if (previewShown) Compat.pictureTexture(PREVIEW, pixW, pixH, argb);
        return previewShown;
    }

    @Override
    public void removed() {
        super.removed();
        if (previewKey != null) {
            Compat.releaseTexture(PREVIEW);
            previewKey = null;
        }
    }

    @Override
    public void onClose() {
        // Esc: the choices on this screen are dropped; Minecraft's own settings were applied already
        HelperSettings.set(SetupModule.DONE_KEY, "true");
        minecraft.options.save();
        Compat.setScreen(parent);
    }

    // ---------------------------------------------------------------- drawing

    private static final Identifier[] LOGOS = new Identifier[6];

    static {
        for (int i = 0; i < 6; i++) {
            LOGOS[i] = Identifier.fromNamespaceAndPath("vanilla-finest-helper", "textures/gui/setup/logo_" + (i + 1) + "x.png");
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        logo.extractRenderState(g, width, 1.0F);

        // panel
        extractMenuBackground(g, px, py, pw, ph);
        boolean inWorld = minecraft.level != null;
        Identifier headerSep = inWorld ? INWORLD_HEADER_SEPARATOR : HEADER_SEPARATOR;
        Identifier footerSep = inWorld ? INWORLD_FOOTER_SEPARATOR : FOOTER_SEPARATOR;
        Compat.blit(g, footerSep, px, py, 0.0F, 0.0F, pw, 2, 32, 2);
        Compat.blit(g, headerSep, px, py + HEADER - 2, 0.0F, 0.0F, pw, 2, 32, 2);
        Compat.blit(g, footerSep, px, py + ph - FOOTER, 0.0F, 0.0F, pw, 2, 32, 2);
        Compat.blit(g, headerSep, px, py + ph - 2, 0.0F, 0.0F, pw, 2, 32, 2);

        // header: the page name in yellow bold, then "· 1 / 5"
        MutableComponent header = Component.literal(SetupTexts.format("title." + STEP_IDS[step])).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                .append(Component.literal("  ·  " + SetupTexts.format("header.position", step + 1, STEPS)).withStyle(ChatFormatting.GRAY));
        g.centeredText(font, header, width / 2, py + 4, WHITE);

        // footer logo, pixel-exact at GUI scales 1-6
        int scale = Math.max(1, Math.min(6, (int) minecraft.getWindow().getGuiScale()));
        int lw = 129, lh = 15;
        int lx = px + (pw - lw) / 2, ly = py + ph - FOOTER + 2 + (FOOTER - 2 - lh) / 2;
        Compat.blit(g, LOGOS[scale - 1], lx, ly, 0.0F, 0.0F, lw, lh, lw * scale, lh * scale, lw * scale, lh * scale);

        // step content
        if (step == 0 && welcome != null) {
            welcome.extract(g, mouseX, mouseY);
            // the text next to the Languages button (the only painted part of the welcome page; it doesn't scroll)
            for (Consumer<GuiGraphicsExtractor> p : paints) p.accept(g);
        } else {
            g.enableScissor(px + 1, cy, px + pw - 1, cy + ch);
            for (Consumer<GuiGraphicsExtractor> p : paints) p.accept(g);
            g.disableScissor();
            if (contentNeeded > ch) {
                int barX = px + pw - 9, thumbH = Math.max(16, ch * ch / contentNeeded);
                int thumbY = cy + (int) ((ch - thumbH) * (scroll / (double) (contentNeeded - ch)));
                Compat.sprite(g, Identifier.withDefaultNamespace("widget/scroller_background"), barX, cy, 6, ch);
                Compat.sprite(g, Identifier.withDefaultNamespace("widget/scroller"), barX, thumbY, 6, thumbH);
            }
        }

        super.extractRenderState(g, mouseX, mouseY, partialTick);

        if (dropdown != null) {
            dropdown.extract(g, font, mouseX, mouseY);
        } else {
            for (HoverTip t : hoverTips) {
                if (t.over(mouseX, mouseY) && mouseY >= cy && mouseY < cy + ch) {
                    Compat.tooltip(g, font, t.lines(), mouseX, mouseY);
                    break;
                }
            }
            if (step == 0 && welcome != null) {
                URI link = welcome.linkAt(mouseX, mouseY);
                if (link != null) Compat.tooltip(g, font, Component.literal(link.toString()), mouseX, mouseY);
            }
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (dropdown != null) {
            Dropdown d = dropdown;
            dropdown = null;
            if (d.click(event.x(), event.y())) return true;
            return true; // a click outside only closes the list
        }
        if (step == 0 && welcome != null) {
            if (welcome.clickedScrollbar(event.x(), event.y())) return true;
            URI link = welcome.linkAt(event.x(), event.y());
            if (link != null) {
                ConfirmLinkScreen.confirmLinkNow(this, link);
                return true;
            }
        }
        // content widgets scrolled out of the visible area are hidden, so they don't take clicks
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (step == 0 && welcome != null && welcome.dragged(event.y())) return true;
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (welcome != null) welcome.released();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (dropdown != null) return true;
        if (step == 0 && welcome != null && welcome.isOver(mx, my)) return welcome.scrolled(scrollY);
        if (contentNeeded > ch && mx >= px && mx < px + pw && my >= cy && my < cy + ch) {
            int next = (int) Math.max(0, Math.min(contentNeeded - ch, scroll - scrollY * 12));
            if (next != scroll) {
                scroll = next;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}

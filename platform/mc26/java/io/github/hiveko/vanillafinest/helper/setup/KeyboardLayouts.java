package io.github.hiveko.vanillafinest.helper.setup;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The languages of the keyboard layouts set up on the computer, in the system's own order. A player's
 * keyboard says more about the language they type and search in than the system's display language (many
 * use an English Windows with their own keyboard). Read once, on an instance's first start:
 * <ul>
 *   <li>Windows: the layouts under {@code HKCU\Keyboard Layout\Preload} (read with {@code reg query});</li>
 *   <li>macOS: the enabled input sources ({@code defaults read com.apple.HIToolbox});</li>
 *   <li>Linux: {@code setxkbmap -query}, {@code XKB_DEFAULT_LAYOUT} or {@code /etc/default/keyboard}.</li>
 * </ul>
 * Nothing is changed on the computer, and every failure just gives an empty list.
 */
final class KeyboardLayouts {
    private KeyboardLayouts() {}

    /** Languages of the keyboard layouts ("hu", or "pt_BR" where the layout tells the country), first layout first. */
    static List<Locale> locales() {
        Set<Locale> out = new LinkedHashSet<>();
        try {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (os.contains("win")) windows(out);
            else if (os.contains("mac")) mac(out);
            else linux(out);
        } catch (RuntimeException e) {
            // unknown output: no keyboard languages
        }
        return new ArrayList<>(out);
    }

    // ---------------------------------------------------------------- Windows

    private static final Pattern PRELOAD = Pattern.compile("^\\s*(\\d+)\\s+REG_SZ\\s+([0-9a-fA-F]{8})\\s*$");

    /** Windows language ids (the low 10 bits of a layout id) and their languages. */
    private static final Map<Integer, String> WINDOWS_LANGUAGES = Map.ofEntries(
            Map.entry(0x01, "ar"), Map.entry(0x02, "bg"), Map.entry(0x03, "ca"), Map.entry(0x04, "zh"),
            Map.entry(0x05, "cs"), Map.entry(0x06, "da"), Map.entry(0x07, "de"), Map.entry(0x08, "el"),
            Map.entry(0x09, "en"), Map.entry(0x0a, "es"), Map.entry(0x0b, "fi"), Map.entry(0x0c, "fr"),
            Map.entry(0x0d, "he"), Map.entry(0x0e, "hu"), Map.entry(0x0f, "is"), Map.entry(0x10, "it"),
            Map.entry(0x11, "ja"), Map.entry(0x12, "ko"), Map.entry(0x13, "nl"), Map.entry(0x14, "no"),
            Map.entry(0x15, "pl"), Map.entry(0x16, "pt"), Map.entry(0x18, "ro"), Map.entry(0x19, "ru"),
            Map.entry(0x1a, "hr"), Map.entry(0x1b, "sk"), Map.entry(0x1c, "sq"), Map.entry(0x1d, "sv"),
            Map.entry(0x1e, "th"), Map.entry(0x1f, "tr"), Map.entry(0x21, "id"), Map.entry(0x22, "uk"),
            Map.entry(0x23, "be"), Map.entry(0x24, "sl"), Map.entry(0x25, "et"), Map.entry(0x26, "lv"),
            Map.entry(0x27, "lt"), Map.entry(0x29, "fa"), Map.entry(0x2a, "vi"), Map.entry(0x2b, "hy"),
            Map.entry(0x2c, "az"), Map.entry(0x2d, "eu"), Map.entry(0x2f, "mk"), Map.entry(0x36, "af"),
            Map.entry(0x37, "ka"), Map.entry(0x39, "hi"), Map.entry(0x3a, "mt"), Map.entry(0x3c, "ga"),
            Map.entry(0x3e, "ms"), Map.entry(0x3f, "kk"), Map.entry(0x50, "mn"), Map.entry(0x52, "cy"),
            Map.entry(0x56, "gl"), Map.entry(0x6e, "lb"));

    /** Full language ids where the country decides which game language fits. */
    private static final Map<Integer, String[]> WINDOWS_REGIONS = Map.ofEntries(
            Map.entry(0x0416, new String[]{"pt", "BR"}), Map.entry(0x0816, new String[]{"pt", "PT"}),
            Map.entry(0x0804, new String[]{"zh", "CN"}), Map.entry(0x0404, new String[]{"zh", "TW"}),
            Map.entry(0x0c04, new String[]{"zh", "HK"}), Map.entry(0x0c0c, new String[]{"fr", "CA"}),
            Map.entry(0x040c, new String[]{"fr", "FR"}), Map.entry(0x0c07, new String[]{"de", "AT"}),
            Map.entry(0x0807, new String[]{"de", "CH"}), Map.entry(0x0407, new String[]{"de", "DE"}),
            Map.entry(0x080a, new String[]{"es", "MX"}), Map.entry(0x0c0a, new String[]{"es", "ES"}),
            Map.entry(0x040a, new String[]{"es", "ES"}), Map.entry(0x2c0a, new String[]{"es", "AR"}),
            Map.entry(0x0809, new String[]{"en", "GB"}), Map.entry(0x0409, new String[]{"en", "US"}),
            Map.entry(0x0813, new String[]{"nl", "BE"}), Map.entry(0x0413, new String[]{"nl", "NL"}),
            Map.entry(0x081a, new String[]{"sr", "RS"}), Map.entry(0x0c1a, new String[]{"sr", "RS"}),
            Map.entry(0x141a, new String[]{"bs", "BA"}), Map.entry(0x0414, new String[]{"no", "NO"}),
            Map.entry(0x0814, new String[]{"nn", "NO"}));

    private static void windows(Set<Locale> out) {
        String text = run("reg", "query", "HKCU\\Keyboard Layout\\Preload");
        Map<Integer, Integer> byOrder = new TreeMap<>();
        for (String line : text.split("\n")) {
            Matcher m = PRELOAD.matcher(line.replace("\r", ""));
            if (m.matches()) byOrder.put(Integer.parseInt(m.group(1)), (int) (Long.parseLong(m.group(2), 16) & 0xFFFF));
        }
        for (int langId : byOrder.values()) {
            String[] region = WINDOWS_REGIONS.get(langId);
            if (region != null) {
                out.add(Locale.of(region[0], region[1]));
                continue;
            }
            String lang = WINDOWS_LANGUAGES.get(langId & 0x3FF);
            if (lang != null) out.add(Locale.of(lang));
        }
    }

    // ---------------------------------------------------------------- macOS

    private static final Pattern MAC_LAYOUT = Pattern.compile("\"?KeyboardLayout Name\"?\\s*=\\s*\"?([^\";]+)\"?;");

    private static void mac(Set<Locale> out) {
        String text = run("defaults", "read", "com.apple.HIToolbox", "AppleEnabledInputSources");
        Matcher m = MAC_LAYOUT.matcher(text);
        while (m.find()) {
            // "Hungarian", "German", "Swiss French", "Hungarian - QWERTY"
            String name = m.group(1).strip().split("\\s+[-–]\\s+")[0];
            Locale found = byEnglishName(name);
            if (found != null) out.add(found);
        }
        if (text.contains("inputmethod.SCIM")) out.add(Locale.of("zh", "CN"));
        if (text.contains("inputmethod.TCIM")) out.add(Locale.of("zh", "TW"));
        if (text.contains("inputmethod.Kotoeri") || text.contains("inputmethod.Japanese")) out.add(Locale.of("ja"));
        if (text.contains("inputmethod.Korean")) out.add(Locale.of("ko"));
    }

    /** "Hungarian" -> hu, also as the last word ("Swiss German" -> de); layouts like "ABC" or "U.S." match nothing. */
    private static Locale byEnglishName(String name) {
        String last = name.substring(name.lastIndexOf(' ') + 1);
        for (String candidate : new String[]{name, last}) {
            for (String code : Locale.getISOLanguages()) {
                Locale l = Locale.of(code);
                if (l.getDisplayLanguage(Locale.ENGLISH).equalsIgnoreCase(candidate)) return l;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Linux

    private static final Pattern XKB_QUERY = Pattern.compile("(?m)^layout:\\s*(\\S+)");
    private static final Pattern XKB_FILE = Pattern.compile("(?m)^\\s*XKBLAYOUT\\s*=\\s*\"?([^\"\\n]+)\"?");

    /** XKB layout names that are a country, not a language. */
    private static final Map<String, String[]> XKB = Map.ofEntries(
            Map.entry("us", new String[]{"en", "US"}), Map.entry("gb", new String[]{"en", "GB"}),
            Map.entry("cz", new String[]{"cs", ""}), Map.entry("dk", new String[]{"da", ""}),
            Map.entry("se", new String[]{"sv", ""}), Map.entry("jp", new String[]{"ja", ""}),
            Map.entry("kr", new String[]{"ko", ""}), Map.entry("ua", new String[]{"uk", ""}),
            Map.entry("gr", new String[]{"el", ""}), Map.entry("si", new String[]{"sl", ""}),
            Map.entry("ee", new String[]{"et", ""}), Map.entry("rs", new String[]{"sr", ""}),
            Map.entry("il", new String[]{"he", ""}), Map.entry("ir", new String[]{"fa", ""}),
            Map.entry("br", new String[]{"pt", "BR"}), Map.entry("latam", new String[]{"es", "MX"}),
            Map.entry("at", new String[]{"de", "AT"}), Map.entry("ch", new String[]{"de", "CH"}),
            Map.entry("be", new String[]{"nl", "BE"}), Map.entry("cn", new String[]{"zh", "CN"}),
            Map.entry("tw", new String[]{"zh", "TW"}), Map.entry("ca", new String[]{"fr", "CA"}),
            Map.entry("al", new String[]{"sq", ""}), Map.entry("am", new String[]{"hy", ""}),
            Map.entry("by", new String[]{"be", ""}), Map.entry("ge", new String[]{"ka", ""}),
            Map.entry("in", new String[]{"hi", ""}), Map.entry("kz", new String[]{"kk", ""}),
            Map.entry("vn", new String[]{"vi", ""}));

    private static void linux(Set<Locale> out) {
        String layouts = null;
        Matcher m = XKB_QUERY.matcher(run("setxkbmap", "-query"));
        if (m.find()) layouts = m.group(1);
        if (layouts == null) layouts = System.getenv("XKB_DEFAULT_LAYOUT");
        if (layouts == null || layouts.isBlank()) {
            try {
                Matcher f = XKB_FILE.matcher(Files.readString(Path.of("/etc/default/keyboard"), StandardCharsets.UTF_8));
                if (f.find()) layouts = f.group(1);
            } catch (Exception e) {
                // no such file
            }
        }
        if (layouts == null) return;
        for (String layout : layouts.split(",")) {
            String name = layout.strip().toLowerCase(Locale.ROOT);
            int variant = name.indexOf('(');
            if (variant > 0) name = name.substring(0, variant);
            if (name.isEmpty()) continue;
            String[] known = XKB.get(name);
            if (known != null) out.add(Locale.of(known[0], known[1]));
            else if (name.matches("[a-z]{2,3}")) out.add(Locale.of(name));
        }
    }

    // ---------------------------------------------------------------- running a system tool

    /** A system tool's output, or "" when it is missing, fails or takes longer than three seconds. */
    private static String run(String... command) {
        Process process = null;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
            process.getOutputStream().close();
            if (!process.waitFor(3, TimeUnit.SECONDS)) return "";
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return "";
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
    }
}

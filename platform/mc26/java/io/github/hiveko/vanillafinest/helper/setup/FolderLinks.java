package io.github.hiveko.vanillafinest.helper.setup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

import io.github.hiveko.vanillafinest.helper.HelperSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * When a folder (screenshots, schematics, replays, blueprints) is moved out of the modpack, a shortcut to
 * the new place is left in the modpack's own folder, so a player who looks there still finds the files.
 *
 * <p>The shortcut is an ordinary file that opens the folder (Windows: .url, macOS: .webloc, Linux: .desktop),
 * not a folder link: removing the modpack then deletes only the shortcut and never anything in the folder it
 * points to. The file the helper made is remembered in its settings, so it is replaced or removed when the
 * folder changes again (also back to the modpack's own folder).
 */
final class FolderLinks {
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Helper");

    private FolderLinks() {}

    /** After {@code row} was set to {@code value} ("" = the modpack's own folder). */
    static void update(FolderSetup.Row row, String value) {
        String key = "setup.folders.link." + row.name().toLowerCase(Locale.ROOT);
        Path own = FolderSetup.effective(row, "");
        String old = HelperSettings.get(key, "");
        if (!old.isEmpty()) {
            try {
                Files.deleteIfExists(own.resolve(old));
            } catch (IOException | InvalidPathException | SecurityException e) {
                LOGGER.warn("Setup screen: cannot remove the old shortcut {} ({})", old, e.toString());
            }
            HelperSettings.set(key, "");
        }
        if (value == null || value.isBlank()) return;
        Path target;
        try {
            target = Paths.get(value.trim()).toAbsolutePath().normalize();
        } catch (InvalidPathException e) {
            return;
        }
        if (FolderSetup.same(own, target)) return;
        String name = safe(SetupTexts.format("folders.link.name", SetupTexts.format("folders.row." + row.textKey)));
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String uri = target.toUri().toString();
        String file;
        String body;
        if (os.contains("win")) {
            file = name + ".url";
            body = "[InternetShortcut]\r\nURL=" + uri + "\r\n";
        } else if (os.contains("mac")) {
            file = name + ".webloc";
            body = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<!DOCTYPE plist PUBLIC \"-//Apple//DTD PLIST 1.0//EN\" \"http://www.apple.com/DTDs/PropertyList-1.0.dtd\">\n"
                    + "<plist version=\"1.0\">\n<dict>\n\t<key>URL</key>\n\t<string>" + xml(uri) + "</string>\n</dict>\n</plist>\n";
        } else {
            file = name + ".desktop";
            body = "[Desktop Entry]\nType=Link\nName=" + name + "\nIcon=folder\nURL=" + uri + "\n";
        }
        try {
            Files.createDirectories(own);
            Files.writeString(own.resolve(file), body, StandardCharsets.UTF_8);
            HelperSettings.set(key, file);
            LOGGER.info("Setup screen: shortcut {} in {} points to {}", file, own, target);
        } catch (IOException | InvalidPathException | SecurityException e) {
            LOGGER.warn("Setup screen: cannot write the shortcut {} in {} ({})", file, own, e.toString());
        }
    }

    /** A file name without characters that Windows, macOS or Linux refuse. */
    private static String safe(String name) {
        String s = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        while (s.endsWith(".")) s = s.substring(0, s.length() - 1).trim();
        return s.isEmpty() ? "Folder" : s;
    }

    private static String xml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

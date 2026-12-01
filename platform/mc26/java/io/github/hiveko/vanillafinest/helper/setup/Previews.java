package io.github.hiveko.vanillafinest.helper.setup;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The Look page's preview pictures: {@code config/vanilla-finest-helper/setup/previews.zip}, made by Helper Preview
 * Maker (one JPEG per resource pack profile and shader, and {@code previews.json} saying which is which). The pack
 * downloads the zip at install. Shaders are matched by name without version numbers, so the pictures still fit
 * when a shader is updated ("ComplementaryReimagined_r5.10 + EuphoriaPatches_1.11.2" →
 * "complementaryreimagined+euphoriapatches", "Mellow v3.5 Fix.zip" → "mellow").
 */
final class Previews {
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Helper");

    /** "profile id (lower case)|shader family" → picture file in the zip. */
    private static Map<String, String> pictures = Map.of();
    /** Size and time of the zip that {@link #pictures} was read from; re-read when the file changes. */
    private static long loadedSize = -1, loadedTime = -1;

    private Previews() {}

    static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("vanilla-finest-helper").resolve("setup").resolve("previews.zip");
    }

    /** The picture for a profile (its Packed Packs file name) and a shader pack ("" = none), or null. */
    static String find(String profileId, String shaderFile) {
        index();
        return pictures.get(profileId.toLowerCase(Locale.ROOT) + "|" + family(shaderFile));
    }

    /** A shader pack's name without versions and file endings, the parts of a combination joined by "+". */
    static String family(String shaderFile) {
        if (shaderFile == null || shaderFile.isBlank()) return "";
        String name = shaderFile.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        if (name.endsWith(".zip")) name = name.substring(0, name.length() - 4);
        StringBuilder out = new StringBuilder();
        for (String part : name.split("\\+")) {
            String p = part.strip();
            int end = 0;
            while (end < p.length() && Character.isLetter(p.charAt(end))) end++;
            if (end == 0) continue;
            if (!out.isEmpty()) out.append('+');
            out.append(p, 0, end);
        }
        return out.toString();
    }

    private static void index() {
        Path zip = file();
        try {
            if (!Files.isRegularFile(zip)) {
                pictures = Map.of();
                loadedSize = loadedTime = -1;
                return;
            }
            long size = Files.size(zip), time = Files.getLastModifiedTime(zip).toMillis();
            if (size == loadedSize && time == loadedTime) return;
            loadedSize = size;
            loadedTime = time;
            Map<String, String> found = new HashMap<>();
            try (ZipFile z = new ZipFile(zip.toFile())) {
                ZipEntry json = z.getEntry("previews.json");
                if (json == null) {
                    pictures = Map.of();
                    return;
                }
                JsonObject root;
                try (InputStream in = z.getInputStream(json)) {
                    root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                }
                for (JsonElement pe : root.getAsJsonArray("profiles")) {
                    JsonObject p = pe.getAsJsonObject();
                    String id = p.get("id").getAsString().toLowerCase(Locale.ROOT);
                    for (JsonElement se : p.getAsJsonArray("shaders")) {
                        JsonObject s = se.getAsJsonObject();
                        String pack = s.has("pack") && !s.get("pack").isJsonNull() ? s.get("pack").getAsString() : "";
                        String picture = s.get("file").getAsString();
                        if (z.getEntry(picture) != null) found.putIfAbsent(id + "|" + family(pack), picture);
                    }
                }
            }
            pictures = found;
        } catch (Exception e) {
            LOGGER.warn("Could not read the preview pictures in {}", zip, e);
            pictures = Map.of();
        }
    }

    /**
     * A picture from the zip, cut to the shape of {@code w}×{@code h} from the middle and scaled to exactly that many
     * pixels (ARGB, row by row), so it can be drawn one texture pixel per screen pixel. Null if it can't be read.
     */
    static int[] pixels(String picture, int w, int h) {
        if (w <= 0 || h <= 0) return null;
        // image work only, never a window: keeps AWT away from the game window (macOS)
        if (System.getProperty("java.awt.headless") == null) System.setProperty("java.awt.headless", "true");
        try (ZipFile z = new ZipFile(file().toFile())) {
            ZipEntry e = z.getEntry(picture);
            if (e == null) return null;
            byte[] bytes;
            try (InputStream in = z.getInputStream(e)) {
                bytes = in.readAllBytes();
            }
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
            if (src == null) return null;
            BufferedImage img = scale(cover(src, w, h), w, h);
            int[] argb = new int[w * h];
            img.getRGB(0, 0, w, h, argb, 0, w);
            for (int i = 0; i < argb.length; i++) argb[i] |= 0xFF000000;
            return argb;
        } catch (Throwable t) {
            // also no java.desktop module (ImageIO) in an unusual Java: then the placeholder is shown
            LOGGER.warn("Could not show the preview picture {}", picture, t);
            return null;
        }
    }

    /** The middle part of the picture with the shape of w×h. */
    private static BufferedImage cover(BufferedImage src, int w, int h) {
        int sw = src.getWidth(), sh = src.getHeight();
        int cw = sw, ch = (int) Math.round((double) sw * h / w);
        if (ch > sh) {
            ch = sh;
            cw = (int) Math.round((double) sh * w / h);
        }
        return src.getSubimage((sw - cw) / 2, (sh - ch) / 2, cw, ch);
    }

    /** Smooth downscaling: halving steps while more than twice too big, then one bicubic step. */
    private static BufferedImage scale(BufferedImage img, int w, int h) {
        BufferedImage cur = copy(img, img.getWidth(), img.getHeight());
        while (cur.getWidth() / 2 >= w && cur.getHeight() / 2 >= h) {
            cur = copy(cur, cur.getWidth() / 2, cur.getHeight() / 2);
        }
        return cur.getWidth() == w && cur.getHeight() == h ? cur : copy(cur, w, h);
    }

    private static BufferedImage copy(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }
}

package io.github.hiveko.vanillafinest.helper.folders;

/**
 * Minecraft 1.21.1: the method of {@code net.minecraft.client.Screenshot} that makes the screenshots folder
 * (Screenshot._grab; its first {@code new File(File, String)} is {@code <game folder>/screenshots}). Used by
 * ScreenshotFolderMixin.
 */
public final class ScreenshotSave {
    public static final String METHOD = "_grab";

    private ScreenshotSave() {}
}

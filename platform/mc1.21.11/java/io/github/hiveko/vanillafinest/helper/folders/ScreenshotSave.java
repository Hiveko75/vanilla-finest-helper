package io.github.hiveko.vanillafinest.helper.folders;

/**
 * Minecraft 1.21.11: the method of {@code net.minecraft.client.Screenshot} that makes the screenshots folder
 * (a lambda inside Screenshot.grab; its first {@code new File(File, String)} is {@code <game folder>/screenshots}). Used by
 * ScreenshotFolderMixin.
 */
public final class ScreenshotSave {
    public static final String METHOD = "lambda$grab$2";

    private ScreenshotSave() {}
}

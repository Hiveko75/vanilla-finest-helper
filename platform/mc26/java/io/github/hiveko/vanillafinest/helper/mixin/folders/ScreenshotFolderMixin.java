package io.github.hiveko.vanillafinest.helper.mixin.folders;

import java.io.File;
import java.nio.file.Path;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.hiveko.vanillafinest.helper.folders.Folders;
import io.github.hiveko.vanillafinest.helper.folders.ScreenshotSave;
import net.minecraft.client.Screenshot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Where the game saves screenshots, when Screenshot Gallery is not installed: the game makes
 * {@code <game folder>/screenshots} at the start of its save step ({@link ScreenshotSave#METHOD}, which differs
 * between versions); here that folder is replaced by the helper's screenshot folder setting when one is set.
 * Read at every screenshot, so a change counts at once. Essential's screenshot key goes through the same step.
 * Not applied with Screenshot Gallery, which has its own setting (see MixinPlugin).
 */
@Mixin(Screenshot.class)
public abstract class ScreenshotFolderMixin {
    @ModifyExpressionValue(method = ScreenshotSave.METHOD,
            at = @At(value = "NEW", target = "(Ljava/io/File;Ljava/lang/String;)Ljava/io/File;", ordinal = 0),
            require = 0)
    private static File vanillaFinest$screenshotFolder(File original) {
        if (!Folders.SCREENSHOTS.active()) return original;
        Path folder = Folders.override(Folders.SCREENSHOTS);
        return folder != null ? folder.toFile() : original;
    }
}

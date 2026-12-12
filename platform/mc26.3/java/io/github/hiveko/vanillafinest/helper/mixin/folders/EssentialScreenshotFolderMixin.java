package io.github.hiveko.vanillafinest.helper.mixin.folders;

import java.io.File;
import java.nio.file.Path;

import io.github.hiveko.vanillafinest.helper.folders.Folders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Essential's Screenshot Manager lists, watches and saves edited pictures in the folder that
 * {@code gg.essential.util.HelpersKt.getScreenshotFolder()} returns ({@code <game folder>/screenshots}, or
 * Shared Resources' folder). Essential has no setting for it, so it is replaced here by the helper's
 * screenshot folder setting when one is set. Essential asks once when it starts and keeps watching that
 * folder, so a change counts after a restart. Essential is closed source: if the method is not found, the
 * hook is skipped and Essential uses its own folder.
 */
@Pseudo
@Mixin(targets = "gg.essential.util.HelpersKt", remap = false)
public abstract class EssentialScreenshotFolderMixin {
    @Inject(method = "getScreenshotFolder", at = @At("HEAD"), cancellable = true, require = 0)
    private static void vanillaFinest$screenshotFolder(CallbackInfoReturnable<File> cir) {
        if (!Folders.SCREENSHOTS.active()) return;
        Path folder = Folders.override(Folders.SCREENSHOTS);
        if (folder != null) cir.setReturnValue(folder.toFile());
    }
}

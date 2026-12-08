package io.github.hiveko.vanillafinest.helper.mixin.datapacks;

import io.github.hiveko.vanillafinest.helper.datapacks.RetiredDatapacks;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Before the game lists a world's data packs (when a world is opened), data packs of another version of the
 * modpack that do not load with this one are moved out of the world ({@link RetiredDatapacks}).
 */
@Mixin(ServerPacksSource.class)
public abstract class RetiredDatapacksMixin {
    @Inject(method = "createPackRepository(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;)Lnet/minecraft/server/packs/repository/PackRepository;",
            at = @At("HEAD"), require = 0)
    private static void vanillaFinest$moveRetired(LevelStorageSource.LevelStorageAccess access,
                                                  CallbackInfoReturnable<PackRepository> cir) {
        RetiredDatapacks.moveOut(access.getLevelPath(LevelResource.DATAPACK_DIR));
    }
}

package net.magicterra.stagewright.mixin.client;

import net.magicterra.stagewright.client.WorldDrawing;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.LevelLoadStatusManager;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets the loading screen close on a client that does not draw the world; see {@link WorldDrawing#sectionShown}. */
@Mixin(LevelLoadStatusManager.class)
public abstract class LevelLoadStatusManagerMixin {

    @Shadow
    @Final
    private ClientLevel level;

    @Redirect(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiled(Lnet/minecraft/core/BlockPos;)Z"))
    // Mixin calls this handler by its annotation.
    @SuppressWarnings("PMD.UnusedPrivateMethod")
    private boolean stagewright$sectionShown(LevelRenderer renderer, BlockPos pos) {
        return WorldDrawing.sectionShown(renderer, level, pos);
    }
}

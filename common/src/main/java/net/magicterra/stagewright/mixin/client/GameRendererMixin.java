package net.magicterra.stagewright.mixin.client;

import net.magicterra.stagewright.client.WorldDrawing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaves the world undrawn on a client its scene did not ask to draw it; see {@link WorldDrawing}. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true)
    // Mixin calls this handler by its annotation.
    @SuppressWarnings("PMD.UnusedPrivateMethod")
    private void stagewright$leaveTheWorldUndrawn(DeltaTracker delta, CallbackInfo ci) {
        if (WorldDrawing.skipped()) {
            WorldDrawing.standIn((GameRenderer) (Object) this, delta);
            ci.cancel();
        }
    }
}

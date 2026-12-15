package net.magicterra.stagewright.mixin;

import net.magicterra.stagewright.lockstep.ServerLockstep;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Holds a scene server between two ticks while a client it drives has not run its tick; see {@link ServerLockstep}.
 * Between ticks the server runs its queued tasks for as long as it has time, and the client's input and answer are
 * among them, so it is given time until they have run.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerLockstepMixin {

    @Inject(method = "haveTime", at = @At("RETURN"), cancellable = true)
    @SuppressWarnings("PMD.UnusedPrivateMethod") // Mixin calls it
    private void stagewright$waitForTheClients(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ServerLockstep.waiting()) {
            cir.setReturnValue(true);
        }
    }
}

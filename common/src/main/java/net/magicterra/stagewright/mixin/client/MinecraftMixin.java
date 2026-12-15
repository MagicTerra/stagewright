package net.magicterra.stagewright.mixin.client;

import net.magicterra.stagewright.client.ClientLockstep;
import net.magicterra.stagewright.client.ClientTicks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ticks a client a scene run drives at its server's rate ({@link ClientTicks}), and in step with its server while the
 * server sends lockstep pings ({@link ClientLockstep}).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "getTickTargetMillis", at = @At("HEAD"), cancellable = true)
    // Mixin calls this handler by its annotation, and the target's parameter is the signature Mixin requires.
    @SuppressWarnings({"PMD.UnusedPrivateMethod", "PMD.UnusedFormalParameter"})
    private void stagewright$keepTheServersRate(float vanillaMillis, CallbackInfoReturnable<Float> cir) {
        Float millis = ClientTicks.targetMillis(((Minecraft) (Object) this).level);
        if (millis != null) {
            cir.setReturnValue(millis);
        }
    }

    // The clock is still advanced every frame, as what it measures between ticks is what a drawn frame interpolates by.
    @Redirect(
            method = "runTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/DeltaTracker$Timer;advanceTime(JZ)I"))
    @SuppressWarnings("PMD.UnusedPrivateMethod") // Mixin calls it
    private int stagewright$ticksInStep(DeltaTracker.Timer clock, long millis, boolean running) {
        return ClientLockstep.ticks((Minecraft) (Object) this, clock.advanceTime(millis, running));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    @SuppressWarnings({"PMD.UnusedPrivateMethod", "PMD.UnusedFormalParameter"}) // Mixin calls it with its signature
    private void stagewright$answerTheTick(CallbackInfo ci) {
        ClientLockstep.afterTick((Minecraft) (Object) this);
    }
}

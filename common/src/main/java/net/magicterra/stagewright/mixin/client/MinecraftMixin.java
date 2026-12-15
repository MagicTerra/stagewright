package net.magicterra.stagewright.mixin.client;

import net.magicterra.stagewright.client.ClientTicks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ticks a client a scene run drives at its server's rate; see {@link ClientTicks}. */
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
}

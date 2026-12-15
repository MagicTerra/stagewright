package net.magicterra.stagewright.mixin.client;

import net.magicterra.stagewright.client.ClientLockstep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds the answer to a lockstep ping until the client has run its tick; see {@link ClientLockstep}. */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonPacketListenerLockstepMixin {

    @Shadow
    @Final
    protected Minecraft minecraft;

    @Inject(
            method = "handlePing",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V",
                            shift = At.Shift.AFTER),
            cancellable = true)
    @SuppressWarnings("PMD.UnusedPrivateMethod") // Mixin calls it
    private void stagewright$answerAfterTheTick(ClientboundPingPacket packet, CallbackInfo ci) {
        if (ClientLockstep.defer(minecraft, packet.getId())) {
            ci.cancel();
        }
    }
}

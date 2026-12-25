package net.magicterra.stagewright.mixin;

import net.magicterra.stagewright.lockstep.ServerLockstep;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Takes a client's answer to a lockstep ping; see {@link ServerLockstep}. Vanilla reads an answer on the network
 * thread, and taken there it could let the next tick start before the input the client sent ahead of it had run; moved
 * to the server thread it runs after that input, in the order the client sent them.
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonPacketListenerLockstepMixin {

    @Shadow
    @Final
    protected MinecraftServer server;

    @Inject(method = "handlePong", at = @At("HEAD"))
    @SuppressWarnings({"PMD.UnusedPrivateMethod", "PMD.UnusedFormalParameter"}) // Mixin calls it with its signature
    private void stagewright$answered(ServerboundPongPacket packet, CallbackInfo ci) {
        if (ServerLockstep.isAnswer(packet.getId())) {
            ServerCommonPacketListenerImpl self = (ServerCommonPacketListenerImpl) (Object) this;
            PacketUtils.ensureRunningOnSameThread(packet, self, server);
            ServerLockstep.answered(self, packet.getId());
        }
    }
}

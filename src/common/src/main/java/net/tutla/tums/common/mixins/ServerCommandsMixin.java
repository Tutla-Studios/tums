package net.tutla.tums.common.mixins;

import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.tutla.tums.common.TumsClientCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells which commands the server has, before a loader adds those of the client to them */
@Mixin(ClientCommonPacketListenerImpl.class)
public class ServerCommandsMixin {
    @Inject(method = "handleCommands", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"))
    private void tums$serverCommands(ClientboundCommandsPacket packet, CallbackInfo info) {
        TumsClientCommands.serverHas(packet);
    }
}

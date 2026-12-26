package net.tutla.tums.common.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.brigadier.tree.RootCommandNode;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.tutla.tums.common.TumsClientCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tells which commands the server has, before a loader adds those of the client to them */
@Mixin(ClientPacketListener.class)
public class ServerCommandsMixin {
    @ModifyExpressionValue(method = "handleCommands", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ClientboundCommandsPacket;getRoot(Lnet/minecraft/commands/CommandBuildContext;Lnet/minecraft/network/protocol/game/ClientboundCommandsPacket$NodeBuilder;)Lcom/mojang/brigadier/tree/RootCommandNode;"))
    private RootCommandNode<?> tums$serverCommands(RootCommandNode<?> root) {
        TumsClientCommands.serverHas(root);
        return root;
    }
}

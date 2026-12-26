package net.tutla.tums.common.mixins;

import com.mojang.brigadier.tree.RootCommandNode;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.tutla.tums.common.TumsClientCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Tells which commands the server has, before a loader adds those of the client to them */
@Mixin(ClientPacketListener.class)
public class ServerCommandsMixin {
    @ModifyArg(method = "handleCommands", at = @At(value = "INVOKE",
            target = "Lcom/mojang/brigadier/CommandDispatcher;<init>(Lcom/mojang/brigadier/tree/RootCommandNode;)V"))
    private RootCommandNode<?> tums$serverCommands(RootCommandNode<?> root) {
        TumsClientCommands.serverHas(root);
        return root;
    }
}

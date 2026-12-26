package net.tutla.tums.mixin;

import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.tutla.tums.common.TumsEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
public class CommandsMixin {
    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private void tums$performCommand(ParseResults<CommandSourceStack> parsed, String command, CallbackInfo ci) {
        CommandSourceStack source = parsed.getContext().getSource();
        ServerPlayer player = source.getPlayer();
        if (player != null && TumsEvents.command(player, command)) ci.cancel();
    }
}

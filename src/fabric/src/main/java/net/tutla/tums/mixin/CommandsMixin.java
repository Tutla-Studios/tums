package net.tutla.tums.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import net.minecraft.server.level.ServerPlayer;
import net.tutla.tums.common.TumsEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
public class CommandsMixin {
    @Inject(method = "performCommand", at = @At("HEAD"))
    private static void tums$performCommand(CommandSourceStack source, ParseBox.Result parsed, String command, CallbackInfo ci) {
        ServerPlayer player = source.getPlayer();
        if (player != null) {
            TumsEvents.player("PLAYER_COMMAND", player, "event_command", command);
        }
    }
}

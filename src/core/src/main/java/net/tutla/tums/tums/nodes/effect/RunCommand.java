package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Runs a command as the server itself, with or without the `/`.
///
/// ```lua
/// on player_sleep
///     run_command "time set day"
/// end
/// ```
///
/// @tums.usage run_command [text]
public class RunCommand extends PlatformEffect {
    public RunCommand(TusanContext ctx) {
        super(ctx);
    }

    public RunCommand create() {
        String command = text().strip();
        if (command.isEmpty() || command.equals("/")) interpreter.error("EffectError", "There is no command to run", null);
        onServer(server -> server.runCommand(command.startsWith("/") ? command.substring(1) : command));
        return this;
    }
}

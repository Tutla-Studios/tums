package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### run_command
/// ```run_command [command]```
///
/// - Runs a command as the server's console, with or without the `/`: `run_command "time set day"`
public class RunCommand extends PlatformEffect {
    public RunCommand(TusanContext ctx) {
        super(ctx);
    }

    public RunCommand create() {
        String command = text();
        onServer(server -> server.runCommand(command.startsWith("/") ? command.substring(1) : command));
        return this;
    }
}

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### gamemode
/// ```gamemode [player] to [gamemode]```
///
/// - Changes the player's gamemode to `"survival"`, `"creative"`, `"adventure"` or `"spectator"`, or `GAMEMODE_SURVIVAL` and so on
public class Gamemode extends PlatformEffect {
    public Gamemode(TusanContext ctx) {
        super(ctx);
    }

    public Gamemode create() {
        Object player = target();
        expect("to");
        String gamemode = text();
        onServer(server -> server.gamemode(player, gamemode));
        return this;
    }
}

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Changes a player's gamemode, to `GAMEMODE_SURVIVAL`, `GAMEMODE_CREATIVE`, `GAMEMODE_ADVENTURE` or `GAMEMODE_SPECTATOR`. Text like `"creative"` works too.
///
/// ```lua
/// on player_join
///     gamemode event_player to GAMEMODE_ADVENTURE
/// end
/// ```
///
/// @tums.usage gamemode [player] to [gamemode]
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

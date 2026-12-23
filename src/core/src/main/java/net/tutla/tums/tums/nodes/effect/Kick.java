package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Disconnects a player from the server.
///
/// - Without a reason they see `Kicked`
///
/// ```lua
/// on player_chat
///     if event_message == "kick me" then
///         kick event_player, "You asked for it"
///     end
/// end
/// ```
///
/// @tums.usage kick [player]
/// @tums.usage kick [player], [text]
public class Kick extends PlatformEffect {
    public Kick(TusanContext ctx) {
        super(ctx);
    }

    public Kick create() {
        Object player = target();
        String reason = acceptComma() ? message() : "Kicked";
        onServer(server -> server.kick(player, reason));
        return this;
    }
}

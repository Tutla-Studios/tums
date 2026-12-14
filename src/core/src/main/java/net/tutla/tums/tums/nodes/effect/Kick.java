package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### kick
/// ```kick [player], [reason]```
///
/// - Disconnects the player from the server
/// - The reason can be left out: `kick event_player`
public class Kick extends PlatformEffect {
    public Kick(TusanContext ctx) {
        super(ctx);
    }

    public Kick create() {
        Object player = target();
        String reason = acceptComma() ? text() : "Kicked";
        onServer(server -> server.kick(player, reason));
        return this;
    }
}

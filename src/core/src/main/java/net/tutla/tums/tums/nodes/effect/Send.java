package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### send
/// ```send [expression] to [player]```
///
/// - Sends the player a chat message only they see
/// - Example: `send "hi" to event_player`
public class Send extends PlatformEffect {
    public Send(TusanContext ctx) {
        super(ctx);
    }

    public Send create() {
        String text = text();
        expect("to");
        Object player = target();
        onServer(server -> server.send(player, text));
        return this;
    }
}

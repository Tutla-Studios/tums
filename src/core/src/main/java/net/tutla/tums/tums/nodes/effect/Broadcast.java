package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### broadcast
/// ```broadcast [expression]```
///
/// - Sends every player a chat message
public class Broadcast extends PlatformEffect {
    public Broadcast(TusanContext ctx) {
        super(ctx);
    }

    public Broadcast create() {
        String text = text();
        onServer(server -> server.broadcast(text));
        return this;
    }
}

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### say
/// ```say [expression]```
///
/// - Sends a chat message as you
/// - Text starting with `/` runs as a command: `say "/home"`
public class Say extends PlatformEffect {
    public Say(TusanContext ctx) {
        super(ctx);
    }

    public Say create() {
        String text = text();
        onClient(client -> client.say(text));
        return this;
    }
}

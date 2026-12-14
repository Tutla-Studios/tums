package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### show
/// ```show [expression]```
///
/// - Shows a message in your chat that only you see
public class Show extends PlatformEffect {
    public Show(TusanContext ctx) {
        super(ctx);
    }

    public Show create() {
        String text = text();
        onClient(client -> client.show(text));
        return this;
    }
}

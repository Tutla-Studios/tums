package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### copy
/// ```copy [expression]```
///
/// - Copies text to your clipboard
public class Copy extends PlatformEffect {
    public Copy(TusanContext ctx) {
        super(ctx);
    }

    public Copy create() {
        String text = text();
        onClient(client -> client.copy(text));
        return this;
    }
}

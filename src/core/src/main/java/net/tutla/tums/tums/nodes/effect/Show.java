package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Shows a message in your chat that only you see.
///
/// ```lua
/// on scroll_up
///     show "You scrolled"
/// end
/// ```
///
/// @tums.usage show [text]
public class Show extends PlatformEffect {
    public Show(TusanContext ctx) {
        super(ctx);
    }

    public Show create() {
        String text = message();
        onClient(client -> client.show(text));
        return this;
    }
}

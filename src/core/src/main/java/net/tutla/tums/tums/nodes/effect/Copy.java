package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Copies text to your clipboard.
///
/// ```lua
/// on middle_click
///     copy "https://tutla.net"
/// end
/// ```
///
/// @tums.usage copy [text]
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

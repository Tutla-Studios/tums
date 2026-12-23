package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Shows a notification in the top right corner of your screen, with a second line of text if you give one.
///
/// ```lua
/// on attack
///     toast "Ouch", "You hit " + event_entity
/// end
/// ```
///
/// @tums.usage toast [text]
/// @tums.usage toast [text], [text]
public class Toast extends PlatformEffect {
    public Toast(TusanContext ctx) {
        super(ctx);
    }

    public Toast create() {
        String title = message();
        String text = acceptComma() ? message() : "";
        onClient(client -> client.toast(title, text));
        return this;
    }
}

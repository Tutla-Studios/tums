package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### toast
/// ```toast [title], [text]```
///
/// - Shows a notification in the top right corner
/// - The text can be left out: `toast "Done"`
public class Toast extends PlatformEffect {
    public Toast(TusanContext ctx) {
        super(ctx);
    }

    public Toast create() {
        String title = text();
        String text = acceptComma() ? text() : "";
        onClient(client -> client.toast(title, text));
        return this;
    }
}

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### title
/// ```title [title], [subtitle] to [player]```
///
/// - Shows big text in the middle of the player's screen
/// - The subtitle can be left out: `title "Hi" to event_player`
public class Title extends PlatformEffect {
    public Title(TusanContext ctx) {
        super(ctx);
    }

    public Title create() {
        String title = text();
        String subtitle = acceptComma() ? text() : "";
        expect("to");
        Object player = target();
        onServer(server -> server.title(player, title, subtitle));
        return this;
    }
}

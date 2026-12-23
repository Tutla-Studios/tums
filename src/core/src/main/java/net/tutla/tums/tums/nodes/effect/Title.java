package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Shows big text in the middle of a player's screen, with smaller text under it if you give a second one.
///
/// ```lua
/// on player_join
///     title "Welcome", "Have fun" to event_player
/// end
/// ```
///
/// @tums.usage title [text] to [player]
/// @tums.usage title [text], [text] to [player]
public class Title extends PlatformEffect {
    public Title(TusanContext ctx) {
        super(ctx);
    }

    public Title create() {
        String title = message();
        String subtitle = acceptComma() ? message() : "";
        expect("to");
        Object player = target();
        askServer(server -> server.title(player, title, subtitle));
        return this;
    }
}

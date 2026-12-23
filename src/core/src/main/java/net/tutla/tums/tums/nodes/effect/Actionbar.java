package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Shows text above a player's hotbar.
///
/// ```lua
/// on player_jump
///     actionbar "Boing" to event_player
/// end
/// ```
///
/// @tums.usage actionbar [text] to [player]
public class Actionbar extends PlatformEffect {
    public Actionbar(TusanContext ctx) {
        super(ctx);
    }

    public Actionbar create() {
        String text = text();
        expect("to");
        Object player = target();
        onServer(server -> server.actionbar(player, text));
        return this;
    }
}

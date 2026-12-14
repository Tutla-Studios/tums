package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### actionbar
/// ```actionbar [expression] to [player]```
///
/// - Shows text above the player's hotbar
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

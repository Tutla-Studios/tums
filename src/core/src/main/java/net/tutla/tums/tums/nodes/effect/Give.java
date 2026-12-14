package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### give
/// ```give [item], [amount] to [player]```
///
/// - Gives the player an item, by its name: `give ITEM_DIAMOND, 5 to event_player` or `give "diamond", 5 to event_player`
/// - The amount can be left out and is 1 then. What does not fit in their inventory is dropped
public class Give extends PlatformEffect {
    public Give(TusanContext ctx) {
        super(ctx);
    }

    public Give create() {
        String item = text();
        int amount = acceptComma() ? wholeNumber() : 1;
        expect("to");
        Object player = target();
        onServer(server -> server.give(player, item, amount));
        return this;
    }
}

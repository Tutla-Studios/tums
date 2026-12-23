package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;

/// ### give
/// ```give [item], [amount] to [player]```
///
/// - Gives the player an item, by its name: `give ITEM_DIAMOND, 5 to event_player` or `give "diamond", 5 to event_player`
/// - Also gives an item you made with `create`, or one like `event_item`, with its name, enchantments and all: `give sword to event_player`
/// - The amount can be left out and is 1 then, or the `amount` you gave the item. What does not fit in their inventory is dropped
public class Give extends PlatformEffect {
    public Give(TusanContext ctx) {
        super(ctx);
    }

    public Give create() {
        Object item = value();
        if (!(item instanceof String) && !(item instanceof TumsObject)) {
            interpreter.error("TypeError", "give needs an item made with create, or the name of one", null);
        }
        Integer amount = acceptComma() ? (Integer) wholeNumber() : null;
        expect("to");
        Object player = target();
        onServer(server -> server.give(player, item, amount));
        return this;
    }
}

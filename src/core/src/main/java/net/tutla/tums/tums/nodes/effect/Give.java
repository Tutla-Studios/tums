package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;

/// Gives a player an item.
///
/// - Takes the name of an item, one you made with `create`, or one like `event_item`, with its name, enchantments and all. A block made with `create` is given as its item
/// - The amount is a whole number, up to 100 stacks. Left out it is 1, or the `amount` you gave the item you created
/// - What does not fit in their inventory is dropped
///
/// ```lua
/// on player_join
///     give ITEM_DIAMOND, 5 to event_player
///     give "bread" to event_player
/// end
/// ```
///
/// @tums.usage give [item] to [player]
/// @tums.usage give [item], [number] to [player]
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

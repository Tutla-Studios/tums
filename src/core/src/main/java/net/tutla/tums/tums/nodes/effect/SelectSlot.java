package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Switches to a slot of your hotbar, from 1 to 9.
///
/// ```lua
/// on attack
///     select_slot 1
/// end
/// ```
///
/// @tums.usage select_slot [number]
public class SelectSlot extends PlatformEffect {
    public SelectSlot(TusanContext ctx) {
        super(ctx);
    }

    public SelectSlot create() {
        int slot = wholeNumber();
        onClient(client -> client.selectSlot(slot));
        return this;
    }
}

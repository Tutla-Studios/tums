package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### select_slot
/// ```select_slot [number]```
///
/// - Switches to a hotbar slot, 1 to 9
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

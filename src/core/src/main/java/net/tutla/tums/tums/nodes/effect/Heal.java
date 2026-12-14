package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### heal
/// ```heal [entity] by [amount]```
///
/// - Gives the player or entity health back. 2 is one heart
/// - Without `by [amount]` it is healed fully: `heal event_player`
public class Heal extends PlatformEffect {
    public Heal(TusanContext ctx) {
        super(ctx);
    }

    public Heal create() {
        Object entity = target();
        Double amount = accept("by") ? (Double) number() : null;
        onServer(server -> server.heal(entity, amount));
        return this;
    }
}

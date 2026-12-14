package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### damage
/// ```damage [entity] by [amount]```
///
/// - Hurts the player or entity. 2 is one heart, before armor
public class Damage extends PlatformEffect {
    public Damage(TusanContext ctx) {
        super(ctx);
    }

    public Damage create() {
        Object entity = target();
        expect("by");
        double amount = number();
        onServer(server -> server.damage(entity, amount));
        return this;
    }
}

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Gives a player or an entity health back.
///
/// - 2 is one heart, and it never goes over `max_health`
/// - Without an amount it is healed fully
///
/// ```lua
/// on level_change
///     heal event_player
/// end
/// ```
///
/// @tums.usage heal [entity]
/// @tums.usage heal [entity] by [number]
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

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Hurts a player or an entity.
///
/// - 2 is one heart, before armor takes its part
///
/// ```lua
/// on block_break
///     if event_block == BLOCK_CACTUS then
///         damage event_player by 2
///     end
/// end
/// ```
///
/// @tums.usage damage [entity] by [number]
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

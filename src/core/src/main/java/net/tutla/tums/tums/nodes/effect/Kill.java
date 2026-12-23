package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Kills a player or an entity. The `event_cause` of its death is `generic_kill`, as with the `/kill` command.
///
/// ```lua
/// on entity_use
///     if event_entity == ENTITY_CREEPER then
///         kill event_entity
///     end
/// end
/// ```
///
/// @tums.usage kill [entity]
public class Kill extends PlatformEffect {
    public Kill(TusanContext ctx) {
        super(ctx);
    }

    public Kill create() {
        Object entity = target();
        onServer(server -> server.kill(entity));
        return this;
    }
}

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Moves a player or an entity to a place in the world it is in, still looking the same way.
///
/// - To send it to another world, change its `world` property first: `change event_player's world to WORLD_THE_NETHER`
///
/// ```lua
/// on player_respawn
///     teleport event_player to 10, 64, -5
/// end
/// ```
///
/// @tums.usage teleport [entity] to [x], [y], [z]
public class Teleport extends PlatformEffect {
    public Teleport(TusanContext ctx) {
        super(ctx);
    }

    public Teleport create() {
        Object entity = target();
        expect("to");
        double x = number();
        expectComma();
        double y = number();
        expectComma();
        double z = number();
        onServer(server -> server.teleport(entity, x, y, z));
        return this;
    }
}

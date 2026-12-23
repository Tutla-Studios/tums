package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.tusan.TusanContext;

/// Spawns an entity in the world.
///
/// - Takes an entity made with `create`, or one by its name
/// - The world can be left out, and is the overworld then
/// - That place has to be loaded, so near a player
///
/// ```lua
/// create entity ENTITY_ZOMBIE as guard
/// change guard's nametag to "Guard"
/// change guard's helmet to ITEM_IRON_HELMET
///
/// on player_respawn
///     spawn guard at event_player's x, event_player's y, event_player's z, event_player's world
/// end
/// ```
///
/// @tums.usage spawn [entity] at [x], [y], [z]
/// @tums.usage spawn [entity] at [x], [y], [z], [world]
public class Spawn extends PlatformEffect {
    public Spawn(TusanContext ctx) {
        super(ctx);
    }

    public Spawn create() {
        Blueprint entity = blueprint(Blueprint.Kind.ENTITY);
        Position at = position();
        onServer(server -> server.spawn(entity, at.world(), at.x(), at.y(), at.z()));
        return this;
    }
}

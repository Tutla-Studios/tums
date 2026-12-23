package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.tusan.TusanContext;

/// ### spawn
/// ```spawn [entity] at [x], [y], [z], [world]```
///
/// - Spawns an entity made with `create`, or one by its name: `spawn ENTITY_PIG at 10, 64, -5`
/// - The world can be left out and is the overworld then. That place has to be loaded, so near a player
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

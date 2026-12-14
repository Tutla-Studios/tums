package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### kill
/// ```kill [entity]```
///
/// - Kills the player or entity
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

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### teleport
/// ```teleport [entity] to [x], [y], [z]```
///
/// - Moves the player or entity, within the world it is in
/// - Example: `teleport event_player to 10, 64, -5`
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

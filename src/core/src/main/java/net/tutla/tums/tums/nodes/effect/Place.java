package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.tusan.TusanContext;

/// ### place
/// ```place [block] at [x], [y], [z], [world]```
///
/// - Places a block made with `create`, or one by its name: `place BLOCK_STONE at 10, 64, -5`
/// - The world can be left out and is the overworld then: `place door at 0, 70, 0, WORLD_THE_NETHER`
public class Place extends PlatformEffect {
    public Place(TusanContext ctx) {
        super(ctx);
    }

    public Place create() {
        Blueprint block = blueprint(Blueprint.Kind.BLOCK);
        Position at = position();
        onServer(server -> server.place(block, at.world(), (int) Math.floor(at.x()), (int) Math.floor(at.y()), (int) Math.floor(at.z())));
        return this;
    }
}

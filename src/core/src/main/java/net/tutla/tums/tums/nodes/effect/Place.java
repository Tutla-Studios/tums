package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.tusan.TusanContext;

/// Places a block in the world, in place of what is there.
///
/// - Takes a block made with `create`, or one by its name
/// - The world can be left out, and is the overworld then
/// - A position with decimals is rounded down to the block it is in
///
/// ```lua
/// create block BLOCK_OAK_FENCE_GATE as gate
/// change gate's state to {open: true}
///
/// on server_start
///     place BLOCK_STONE at 10, 64, -5
///     place gate at 0, 70, 0, WORLD_THE_NETHER
/// end
/// ```
///
/// @tums.usage place [block] at [x], [y], [z]
/// @tums.usage place [block] at [x], [y], [z], [world]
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

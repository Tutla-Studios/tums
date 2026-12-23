package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Turns your head.
///
/// - The first number is the yaw: 0 is south, 90 is west, 180 is north and -90 is east
/// - The second is the pitch, from -90 for straight up to 90 for straight down. Anything beyond that is an `EffectError`
///
/// ```lua
/// on key_press
///     if event_key == "n" then
///         look 180, 0
///     end
/// end
/// ```
///
/// @tums.usage look [number], [number]
public class Look extends PlatformEffect {
    public Look(TusanContext ctx) {
        super(ctx);
    }

    public Look create() {
        double yaw = number();
        expectComma();
        double pitch = number();
        onClient(client -> client.look(yaw, pitch));
        return this;
    }
}

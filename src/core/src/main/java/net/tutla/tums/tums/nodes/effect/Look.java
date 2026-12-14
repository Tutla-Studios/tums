package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### look
/// ```look [yaw], [pitch]```
///
/// - Turns your head. Yaw 0 is south and 90 is west, pitch -90 is straight up and 90 straight down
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

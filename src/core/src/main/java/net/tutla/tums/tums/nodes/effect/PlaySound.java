package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// Plays a sound only you hear, by its id. A sound from a resource pack works too.
///
/// ```lua
/// on attack
///     play_sound "entity.pig.ambient"
/// end
/// ```
///
/// @tums.usage play_sound [text]
public class PlaySound extends PlatformEffect {
    public PlaySound(TusanContext ctx) {
        super(ctx);
    }

    public PlaySound create() {
        String sound = text();
        onClient(client -> client.playSound(sound));
        return this;
    }
}

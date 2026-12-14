package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

/// ### play_sound
/// ```play_sound [sound]```
///
/// - Plays a sound only you hear, by its id: `play_sound "entity.pig.ambient"`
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

package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.nodes.base.Name;

import java.util.List;

/// ### change
/// ```change [thing]'s [property] to [expression]```
///
/// - Changes a [player](https://wiki.tutla.net/tums/scripting/types/player), an [entity](https://wiki.tutla.net/tums/scripting/types/entity), an [item](https://wiki.tutla.net/tums/scripting/types/item) or a [block](https://wiki.tutla.net/tums/scripting/types/block) in the game. Their pages list every property
/// - Example: `change event_player's max_health to 40`
/// - Example: `change event_player's EFFECT_SPEED to {level: 2, duration: 30 seconds}`
/// - Example: `change event_player's held_item's name to "Excalibur"`
/// - Also changes what you made with `create`, on the client too
/// - `set event_player's health to 5` only changes what your script remembers, not the player. Use `set` for properties of your own
public class Change extends PlatformEffect {
    public Change(TusanContext ctx) {
        super(ctx);
    }

    public Change create() {
        Name name = new Name(ctx).create();
        if (interpreter.caughtError) return this;
        Variable holder = name.holder;
        if (!(holder instanceof TumsObject object)) {
            if (holder == null) {
                interpreter.error("TypeError", "change needs a property, like event_player's health", List.of("Use set for variables"));
            } else if (holder.value == null) {
                interpreter.error("TypeError", holder.name + " is nothing, so it cannot be changed", null);
            } else {
                interpreter.error("TypeError", holder.name + " is not a player, an entity, an item or a block",
                        List.of("Use set for properties of your own variables"));
            }
            return this;
        }
        String property = name.name;
        expect("to");
        Object value = value();
        if (object instanceof Blueprint made) { // not in the game yet
            run(() -> made.changeHere(property, value));
            return this;
        }
        onServer(server -> server.run(() -> object.change(property, value)));
        return this;
    }
}

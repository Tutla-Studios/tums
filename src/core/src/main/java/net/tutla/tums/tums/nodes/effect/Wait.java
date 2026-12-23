package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.nodes.expression.Expression;

/// Pauses the script for some time.
///
/// - The time is in seconds, and decimals work: `wait 0.5`. With a unit it can be anything: `wait 2 minutes`
/// - Only this script, or this run of an event, waits. The game and every other event keep going
/// - Outside of an event it holds up the scripts that load after this one, and no event runs until every script has loaded
///
/// ```lua
/// on player_join
///     wait 3 seconds
///     send "Welcome!" to event_player
/// end
/// ```
///
/// @tums.usage wait [time]
public class Wait extends Node {
    public Wait(TusanContext ctx){
        super(ctx);
    }

    public Wait create() {
        try {
            // the statement loop has already moved past "wait", so the current token starts the expression
            Object time = new Expression(ctx).create().value;
            if (!(time instanceof Number seconds)) {
                interpreter.error("TypeError", "wait needs a number of seconds", null);
                return this;
            }
            // scripts and event runs have threads of their own, so this pauses only this one
            Thread.sleep(Math.round(seconds.doubleValue() * 1000));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return this;
    }

}

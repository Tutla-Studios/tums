package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.interpreter.ScriptRun;
import net.tutla.tums.platform.Walk;
import net.tutla.tums.tums.TumsTokenType;
import net.tutla.tums.tusan.TusanContext;
import net.tutla.tums.tusan.lexer.TokenType;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.List;

/// Walks forward, backward, left or right, seen from where the player or entity is looking.
///
/// - On the client it walks you, as if you were holding down the key
/// - On the server it moves the player or entity at a player's walking speed, in the direction it was looking at the start
/// - `by` is a number of blocks and `for` is a time: `move forward by 5`, `move left for 2 seconds`
/// - The script goes on once the moving is done
/// - With `by` it can end up a little off, and it gives up when something has been in the way for a second
///
/// ```lua
/// on player_command
///     if event_command == "stepback" then
///         move event_player backward by 3
///     end
/// end
/// ```
///
/// @tums.usage client: move [direction] by [number]
/// @tums.usage client: move [direction] for [time]
/// @tums.usage server: move [entity] [direction] by [number]
/// @tums.usage server: move [entity] [direction] for [time]
public class Move extends PlatformEffect {
    public Move(TusanContext ctx) {
        super(ctx);
    }

    public Move create() {
        Walk.Direction direction = direction(interpreter.currentToken.type);
        Object entity = null;
        if (isClient() && direction == null) {
            interpreter.error("SyntaxError", "This runs on the client, where move needs forward, backward, left or right: it moves you",
                    List.of("Write move forward by 5, or use it in an event of the server like player_join"));
        }
        if (!isClient()) {
            if (direction != null) {
                interpreter.error("SyntaxError", "This runs on the server, where move needs a player or an entity",
                        List.of("Write move [entity] " + interpreter.currentToken.value + " by 5"));
            }
            entity = target();
            direction = direction(interpreter.tokenManager.nextToken().type);
            if (direction == null) interpreter.error("SyntaxError", "Expected forward, backward, left or right", null);
        }

        double blocks = Double.POSITIVE_INFINITY;
        double seconds = Double.POSITIVE_INFINITY;
        if (accept("by")) {
            blocks = number();
            if (interpreter.currentToken.type == PrebuiltTusanTokenType.TIME) {
                interpreter.error("SyntaxError", "by takes a number of blocks", List.of("Use for to move for some time: for 3 seconds"));
            }
        } else if (interpreter.tokenManager.getNextToken().type == TumsTokenType.FOR) {
            expect(TumsTokenType.FOR);
            seconds = number();
        } else {
            interpreter.error("SyntaxError", "move needs to know how far", List.of("Add by 5 for 5 blocks, or for 3 seconds"));
        }
        if (blocks < 0 || seconds < 0) interpreter.error("TypeError", "move needs a number above 0", List.of("Use another direction instead"));

        Walk.Direction way = direction;
        ScriptRun.waits(); // this takes a while
        double far = blocks, time = seconds;
        if (isClient()) {
            onClient(client -> Walk.run(client.walk(way), far, time));
        } else {
            Object who = entity;
            onServer(server -> Walk.run(server.walk(who, way), far, time));
        }
        return this;
    }

    private static Walk.Direction direction(TokenType type) {
        if (type == TumsTokenType.FORWARD) return Walk.Direction.FORWARD;
        if (type == TumsTokenType.BACKWARD) return Walk.Direction.BACKWARD;
        if (type == TumsTokenType.LEFT) return Walk.Direction.LEFT;
        if (type == TumsTokenType.RIGHT) return Walk.Direction.RIGHT;
        return null;
    }
}

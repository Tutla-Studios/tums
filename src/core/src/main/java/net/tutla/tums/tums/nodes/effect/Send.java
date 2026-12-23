package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

import java.util.List;

/// Sends a chat message.
///
/// - On the client it is sent as you, for everyone to read. Text starting with `/` runs as a command: `send "/home"`. It can be at most 256 characters long, on one line and without `§`
/// - On the server it is a message only that player sees, of at most 20000 characters
///
/// ```lua
/// on player_join
///     send "Welcome, " + event_player to event_player
/// end
/// ```
///
/// @tums.usage client: send [text]
/// @tums.usage server: send [text] to [player]
public class Send extends PlatformEffect {
    public Send(TusanContext ctx) {
        super(ctx);
    }

    public Send create() {
        String text = message();
        boolean to = accept("to");
        if (isClient()) {
            if (to) {
                interpreter.error("SyntaxError", "This runs on the client, where send has no to: it sends the message as you",
                        List.of("Write send [message], or use it in an event of the server like player_join"));
            }
            onClient(client -> client.send(text));
            return this;
        }
        if (!to) {
            interpreter.error("SyntaxError", "This runs on the server, where send needs a player to send to",
                    List.of("Write send [message] to [player]"));
        }
        Object player = target();
        askServer(server -> server.send(player, text));
        return this;
    }
}

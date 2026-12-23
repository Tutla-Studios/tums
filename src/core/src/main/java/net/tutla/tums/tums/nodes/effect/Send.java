package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.tusan.TusanContext;

import java.util.List;

/// ### send
/// Sends a chat message. What it does depends on where the script runs:
///
/// On the client: ```send [expression]```
///
/// - Sends the message as you, for everyone to read
/// - Text starting with `/` runs as a command: `send "/home"`
///
/// On a server: ```send [expression] to [player]```
///
/// - Sends the player a message only they see: `send "hi" to event_player`
public class Send extends PlatformEffect {
    public Send(TusanContext ctx) {
        super(ctx);
    }

    public Send create() {
        String text = text();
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
        onServer(server -> server.send(player, text));
        return this;
    }
}

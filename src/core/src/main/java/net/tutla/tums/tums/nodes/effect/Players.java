package net.tutla.tums.tums.nodes.effect;

import net.tutla.tums.platform.object.TumsObject;
import net.tutla.tums.tusan.TusanContext;

import java.util.List;

/** Everyone who is online, for `loop all players in server`: asked of the server, or on the client of its player list */
public class Players extends PlatformEffect {
    /** The players, or empty when that was an error */
    public List<TumsObject> value = List.of();

    public Players(TusanContext ctx) {
        super(ctx);
    }

    public Players create() {
        if (isClient()) {
            onClient(client -> value = client.players());
        } else {
            askServer(server -> value = server.players());
        }
        return this;
    }
}

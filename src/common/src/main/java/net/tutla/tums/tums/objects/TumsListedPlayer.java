package net.tutla.tums.tums.objects;

import net.tutla.tums.platform.object.Properties;
import net.tutla.tums.platform.object.TumsObject;

import java.util.UUID;

/**
 * A player the client only knows from the server's player list, as they are too far away to see. The game has no
 * position, health or items for them, so they have few properties and none that can be changed.
 */
public final class TumsListedPlayer extends TumsObject {
    private final String playerName;
    private final UUID uuid;
    private final String gamemode;
    private final int ping;

    public TumsListedPlayer(String name, String playerName, UUID uuid, String gamemode, int ping) {
        super(name);
        this.playerName = playerName;
        this.uuid = uuid;
        this.gamemode = gamemode;
        this.ping = ping;
        refresh();
    }

    @Override
    public void properties(Properties all) {
        all.readOnly("name", () -> playerName);
        all.readOnly("uuid", () -> uuid);
        all.readOnly("type", () -> "minecraft:player");
        all.readOnly("gamemode", () -> gamemode);
        all.readOnly("ping", () -> ping);
        all.readOnly("javaclass", () -> playerName); // there is no object of theirs, and effects take a name too
    }

    @Override
    protected void prepare() {
        throw new IllegalArgumentException(playerName + " is too far away");
    }

    @Override
    public String toString() {
        return playerName;
    }
}

package net.tutla.tums.platform;

import net.tutla.tums.platform.object.Blueprint;
import net.tutla.tums.platform.object.TumsObject;

import java.util.List;

/**
 * What the server effects do, implemented once for the mod loaders and once for Spigot/Paper.
 * <p>
 * Called from script threads: an implementation moves the work to the server's thread and only returns once
 * it is done, see {@link GameThread}. A target is the loader's own player or entity object, or the name of an
 * online player. Anything the script got wrong (no such item, player not online) is an
 * {@link IllegalArgumentException}, whose message the script's author reads.
 */
public interface ServerActions {
    /** Runs the action on the server's thread and waits for it, see {@link GameThread#run} */
    void run(Runnable action);

    /** Everyone who is online */
    List<TumsObject> players();

    /** The names of everyone who is online. Only on the server's thread */
    List<String> playerNames();

    /** The player by this name, in whichever capitals, or null if they are not online. Only on the server's thread */
    TumsObject player(String name);

    void send(Object player, String text);

    void title(Object player, String title, String subtitle);

    void actionbar(Object player, String text);

    void teleport(Object entity, double x, double y, double z);

    /**
     * @param item   the name of one, one of the loader's own, or a {@link Blueprint}
     * @param amount null for 1, or as many as the blueprint says
     */
    void give(Object player, Object item, Integer amount);

    /** @param world null for the overworld */
    void place(Blueprint block, String world, int x, int y, int z);

    /** @param world null for the overworld */
    void spawn(Blueprint entity, String world, double x, double y, double z);

    Walk.Walker walk(Object entity, Walk.Direction direction);

    /** @param amount how much health to give back, or {@code null} for all of it */
    void heal(Object entity, Double amount);

    void damage(Object entity, double amount);

    void kill(Object entity);

    void gamemode(Object player, String gamemode);

    void kick(Object player, String reason);

    void runCommand(String command);
}

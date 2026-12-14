package net.tutla.tums.platform;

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

    void send(Object player, String text);

    void broadcast(String text);

    void title(Object player, String title, String subtitle);

    void actionbar(Object player, String text);

    void teleport(Object entity, double x, double y, double z);

    void give(Object player, String item, int amount);

    /** @param amount how much health to give back, or {@code null} for all of it */
    void heal(Object entity, Double amount);

    void damage(Object entity, double amount);

    void kill(Object entity);

    void gamemode(Object player, String gamemode);

    void kick(Object player, String reason);

    void runCommand(String command);
}

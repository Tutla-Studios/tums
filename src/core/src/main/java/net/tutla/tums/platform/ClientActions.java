package net.tutla.tums.platform;

import net.tutla.tums.platform.object.TumsObject;

import java.util.List;

/**
 * What the client effects do, on the player whose game this is. Only there on a game client. The same rules
 * as {@link ServerActions} apply, with the client's thread in place of the server's.
 */
public interface ClientActions {
    /** Runs the action on the client's thread and waits for it, see {@link GameThread#run} */
    void run(Runnable action);

    /** Everyone in the player list of the server you are on, you too */
    List<TumsObject> players();

    /** The names of everyone in that list. Only on the client's thread */
    List<String> playerNames();

    /** The player by this name in that list, in whichever capitals, or null if there is none. Only on the client's thread */
    TumsObject player(String name);

    /** The ids of the enchantments or worlds of the server you are on. Only on the client's thread */
    List<String> names(GameNames.Kind kind);

    /** @param text a chat message, or a command when it starts with a slash */
    void send(String text);

    void show(String text);

    void toast(String title, String text);

    void playSound(String sound);

    void copy(String text);

    void look(double yaw, double pitch);

    Walk.Walker walk(Walk.Direction direction);

    /** @param slot 1 to 9 */
    void selectSlot(int slot);

    void swing();
}

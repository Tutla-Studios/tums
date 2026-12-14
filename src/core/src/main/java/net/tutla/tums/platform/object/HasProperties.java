package net.tutla.tums.platform.object;

/** Something of the game's with properties a script can read, and change with the change effect */
public interface HasProperties {
    /** Lists every property: how to read it, and how to change it */
    void properties(Properties all);
}

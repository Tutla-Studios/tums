package net.tutla.tums.common;

import net.tutla.tums.Tums;
import net.tutla.tums.tums.objects.TumsObjects;
import net.tutla.tums.tusan.MinecraftEnvironment;

import java.nio.file.Path;

/** Shared mod-loader initialisation, called from the Fabric and NeoForge entrypoints. */
public final class TumsCommon {
    public static final String MOD_ID = "tums";

    private static volatile TumsObjects objects;

    private TumsCommon() {}

    /** Makes the loader's own players, entities, items and blocks for scripts */
    public static TumsObjects objects() {
        return objects;
    }

    /**
     * @param environment CLIENT on a game client, SERVER on a dedicated server: the side the scripts load on
     * @param loaderObjects the loader's own objects
     */
    public static void init(Path gameDir, MinecraftEnvironment environment, TumsObjects loaderObjects) {
        objects = loaderObjects;
        Tums.setGameNames(new TumsGameNames());
        Tums.init(gameDir.resolve("tums"));
        if (environment == MinecraftEnvironment.CLIENT) {
            TumsClientActions.install(); // its own class, so a dedicated server never loads client classes
        }
        Tums.runScripts(environment);
    }
}

package net.tutla.tums;

import net.tutla.tums.platform.ClientActions;
import net.tutla.tums.platform.CustomContent;
import net.tutla.tums.platform.GameNames;
import net.tutla.tums.platform.ServerActions;
import net.tutla.tums.tums.EventType;
import net.tutla.tums.tums.command.CommandRegistry;
import net.tutla.tums.tums.TumsLanguageInitializer;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.lang.Tusan;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Platform-agnostic bootstrap for Tums. Every platform entrypoint (Fabric, NeoForge, Paper/Spigot)
 * calls {@link #init(Path)} once with its own data directory, then {@link #runScripts(MinecraftEnvironment)}
 * once anything that wants to register custom syntax has had a chance to do so.
 */
public final class Tums {
    private static final Tusan tusan = Tusan.tusan(); // primary language

    public static InterpreterRegistry register = new InterpreterRegistry();

    private static final CommandRegistry commands = new CommandRegistry();

    private static Path tumsDir;
    private static Path scriptsDir;
    private static boolean initialized = false;

    // what the effects act through, null where there is no such side
    private static volatile ServerActions serverActions;
    private static volatile ClientActions clientActions;
    private static volatile GameNames gameNames;
    private static volatile CustomContent customContent;

    private Tums() {}

    public static synchronized void init(Path dataDir) {
        if (initialized) return;
        tumsDir = dataDir;
        scriptsDir = dataDir.resolve("scripts");
        try {
            Files.createDirectories(scriptsDir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        TumsLanguageInitializer.init();
        registerAllDefaultEvents();
        initialized = true;
    }

    public static void runScripts(MinecraftEnvironment environment) {
        TumsAPI.runAllScripts(scriptsDir, tusan, environment);
    }

    public static boolean isInitialized() {
        return initialized;
    }

    public static InterpreterRegistry getRegister() {
        return register;
    }

    public static Tusan getTusan() {
        return tusan;
    }

    /** What the server effects act through, or {@code null} if this platform has not set one */
    public static ServerActions getServerActions() {
        return serverActions;
    }

    public static void setServerActions(ServerActions actions) {
        serverActions = actions;
    }

    /** What the client effects act through, or {@code null} on a server */
    public static ClientActions getClientActions() {
        return clientActions;
    }

    public static void setClientActions(ClientActions actions) {
        clientActions = actions;
    }

    /** What names the game has, or {@code null} if this platform has not said */
    public static GameNames getGameNames() {
        return gameNames;
    }

    public static void setGameNames(GameNames names) {
        gameNames = names;
    }

    /** What scripts added with create custom, or {@code null} where they cannot */
    public static CustomContent getCustomContent() {
        return customContent;
    }

    public static void setCustomContent(CustomContent content) {
        customContent = content;
    }

    /** The commands scripts have made */
    public static CommandRegistry getCommands() {
        return commands;
    }

    public static Path getTumsDir() {
        return tumsDir;
    }

    public static Path getScriptsDir() {
        return scriptsDir;
    }

    private static void registerAllDefaultEvents() {
        for (EventType name : EventType.values()) {
            TumsAPI.addEvent(name.name());
        }
    }
}

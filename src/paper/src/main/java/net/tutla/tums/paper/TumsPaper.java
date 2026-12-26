package net.tutla.tums.paper;

import net.tutla.tums.Tums;
import net.tutla.tums.TumsAPI;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.lang.Tusan;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;

/// Tums is a plugin on Spigot and Paper, and other plugins add syntax to it the same way mods do.
///
/// ## Setting up
///
/// 1. Put the Tums jar in `libs/`, add it as a `compileOnly` dependency in `build.gradle`, and put the same jar in your server's `plugins` folder:
/// ```groovy
/// dependencies {
///     compileOnly files("libs/tums-1.2.0-1.21.11.jar")
/// }
/// ```
/// 2. Depend on it in your `plugin.yml`, so Tums is loaded before your plugin:
/// ```yaml
/// depend: [Tums]
/// ```
/// 3. Register your syntax in `onEnable`. [Getting started](https://wiki.tutla.net/tums/developer) has the token type and the node:
/// ```java
/// public class YourPlugin extends JavaPlugin {
///     @Override
///     public void onEnable() {
///         Tusan tusan = TumsPaper.getTusan();
///         tusan.registerLexerRule(new LexerRule(MyTokenType.HELLO, WordedPattern.makeOneWordPattern("hello"))
///                 .setGroup(PrebuiltTusanTokenGroup.EFFECT));
///         tusan.linkNodeToStatement(MyTokenType.HELLO, HelloNode.class);
///     }
/// }
/// ```
///
/// `TumsPaper.getTusan()` and `TumsAPI.getGlobalTusan()` are the same language, so the rest of the developer docs goes for plugins as well.
///
/// ## When scripts run
///
/// Tums is loaded before your plugin, but only runs the scripts in `plugins/Tums/scripts/` on the first tick of the server. Every plugin is enabled by then, so syntax you register in `onEnable` is there in time. Once the scripts have run, the `server_start` event happens.
///
/// Everything runs in the `SERVER` environment here. There are no client effects, no `create custom`, and no events for keys, scrolling, the middle mouse button or letting go of a button.
///
/// Only what the Bukkit API has is used, so it works on Spigot as well as on Paper.
///
/// ## Methods
///
/// <!-- methods -->
///
/// @tums.title Spigot / Paper
/// @tums.summary Using Tums from a Spigot or Paper plugin
public final class TumsPaper extends JavaPlugin {
    private static TumsPaper instance;
    private final TumsPaperCommands commands = new TumsPaperCommands(this);

    /// Called by the server when Tums loads, before any plugin is enabled. Sets up Tums in `plugins/Tums/`
    @Override
    public void onLoad() {
        instance = this;
        Tums.init(getDataFolder().toPath());
    }

    /// Called by the server when Tums is enabled. Runs the scripts on the first server tick, then fires `SERVER_START`, and starts listening for the other events
    @Override
    public void onEnable() {
        Tums.setGameNames(new TumsPaperNames());
        Tums.setServerActions(new TumsPaperActions(this));
        // Defer script execution so dependent plugins can register syntax in their onEnable first.
        getServer().getScheduler().runTask(this, () -> {
            Tums.runScripts(MinecraftEnvironment.SERVER);
            commands.start();
            TumsAPI.executeEvent("SERVER_START", null, MinecraftEnvironment.SERVER);
        });
        getServer().getPluginManager().registerEvents(new TumsPaperEvents(this), this);
    }

    /// Called by the server when Tums is disabled
    @Override
    public void onDisable() {
        commands.stop();
        Tums.setServerActions(null);
        instance = null;
    }

    /// Returns the running Tums plugin, or `null` while it is disabled
    public static TumsPaper getInstance() {
        return instance;
    }

    /// Returns the global language, the same one as `TumsAPI.getGlobalTusan()`. Register lexer rules and nodes on this
    public static Tusan getTusan() {
        return TumsAPI.getGlobalTusan();
    }

    /// Compiles and runs a single script with the global language, and registers its events
    public static void runScript(Path script) {
        TumsAPI.runScript(script, TumsAPI.getGlobalTusan(), MinecraftEnvironment.SERVER);
    }
}

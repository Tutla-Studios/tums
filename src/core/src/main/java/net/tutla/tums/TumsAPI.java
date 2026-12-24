package net.tutla.tums;

import net.tutla.tums.tusan.interpreter.InterpreterData;
import net.tutla.tums.tusan.interpreter.ScriptRun;
import java.util.Locale;
import java.util.Objects;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.lang.Tusan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.stream.Stream;

/// Mods and plugins can add effects of their own to Tums, run scripts, and fire its events. The API is the same on Fabric, NeoForge and Spigot/Paper.
///
/// First add Tums to your project, as on the [homepage](https://wiki.tutla.net/tums). For a plugin also read [Spigot / Paper](https://wiki.tutla.net/tums/developer/paper).
///
/// ## How it fits together
///
/// 1. The *lexer* cuts a script into *tokens*: words, numbers, signs. [Lexer rules](https://wiki.tutla.net/tums/developer/lexer/rules) tell it which there are
/// 2. The *interpreter* goes through the tokens. For each line it looks up which *node* belongs to the first token
/// 3. The [node](https://wiki.tutla.net/tums/developer/node) reads the rest of the line and does the work
///
/// So a new effect is a token type, a lexer rule and a node.
///
/// ## Your first effect
///
/// This adds `hello "Bob" times 3`. The token type:
///
/// ```java
/// import net.tutla.tums.tusan.lexer.TokenType;
///
/// public enum MyTokenType implements TokenType {
///     HELLO
/// }
/// ```
///
/// The node, which [Parsing](https://wiki.tutla.net/tums/developer/node/parsing) goes through step by step:
///
/// ```java
/// public class HelloNode extends Node {
///     public HelloNode(TusanContext ctx) {
///         super(ctx);
///     }
///
///     @Override
///     public HelloNode create() {
///         Object name = new Expression(ctx).create().value;                                 // "Bob"
///         interpreter.tokenManager.expectToken(PrebuiltTusanTokenType.KEYWORD, "times");    // times
///         interpreter.tokenManager.nextToken();                                             // on to 3
///         Object times = new Expression(ctx).create().value;
///         if (!(times instanceof Number n)) {
///             interpreter.error("TypeError", "hello needs a number of times", null);
///             return this;
///         }
///         for (int i = 0; i < n.intValue(); i++) System.out.println("Hello " + name);
///         return this;
///     }
/// }
/// ```
///
/// And adding both to the language:
///
/// ```java
/// public final class MySyntax {
///     public static void register() {
///         Tusan tusan = TumsAPI.getGlobalTusan();
///         tusan.registerLexerRule(new LexerRule(MyTokenType.HELLO, WordedPattern.makeOneWordPattern("hello"))
///                 .setGroup(PrebuiltTusanTokenGroup.EFFECT));
///         tusan.linkNodeToStatement(MyTokenType.HELLO, HelloNode.class);
///     }
/// }
/// ```
///
/// ## When to register
///
/// Your syntax has to be there before Tums reads its scripts. When that is depends on the loader.
///
/// **Fabric**: Tums starts reading scripts in its own `main` entrypoint, which may well run before yours. Register in a `preLaunch` entrypoint, which always comes first:
///
/// ```java
/// public class MyPreLaunch implements PreLaunchEntrypoint {
///     @Override
///     public void onPreLaunch() {
///         MySyntax.register();
///     }
/// }
/// ```
///
/// ```json
/// "entrypoints": {
///     "preLaunch": ["my.mod.MyPreLaunch"]
/// },
/// "depends": {
///     "tums": "*"
/// }
/// ```
///
/// Do not touch Minecraft's own classes there, as the game has not started yet.
///
/// **NeoForge**: register in the constructor of your `@Mod` class, and tell NeoForge to load your mod before Tums in `neoforge.mods.toml`:
///
/// ```toml
/// [[dependencies.mymod]]
/// modId = "tums"
/// type = "required"
/// versionRange = "[1.1.0,)"
/// ordering = "BEFORE"
/// side = "BOTH"
/// ```
///
/// **Spigot/Paper**: register in `onEnable`. Tums waits with its scripts until every plugin is enabled.
///
/// ## The global language
///
/// `TumsAPI.getGlobalTusan()` is the one [Tusan](https://wiki.tutla.net/tums/developer/creating-your-own) language that Tums and every addon share. What you add to it works in every script in the scripts folder. To run scripts in a language of your own, make another one: [Creating your own language](https://wiki.tutla.net/tums/developer/creating-your-own).
///
/// ## TumsAPI
///
/// <!-- methods -->
///
/// @tums.title Getting started
/// @tums.summary Adding your own syntax to Tums from a mod or plugin
public class TumsAPI {
    /// Returns the registry with the event handlers of every script that has run
    public static InterpreterRegistry getRegister(){
        return Tums.getRegister();
    }

    private static final List<String> eventMappings = new ArrayList<>();
    /// Adds a name to the ones `getEventMappings()` returns. Scripts cannot listen to it yet: only the names in `EventType` work after `on`
    public static void addEvent(String name){
        eventMappings.add(name);
    }
    /// Returns every registered event name
    public static List<String> getEventMappings(){
        return eventMappings;
    }

    /// Returns a new, empty language: no lexer rules and no nodes, not even the Tusan defaults
    public static Tusan blank(){
        return new Tusan();
    }

    /// Returns the [global language](https://wiki.tutla.net/tums/developer#the-global-language) that Tums and every addon share
    public static Tusan getGlobalTusan(){
        return Tums.getTusan();
    }

    /// Runs every file in a folder as a script, one after the other. Folders inside of it are skipped. Returns straight away
    public static void runAllScripts(Path scriptsDir, Tusan tusan, MinecraftEnvironment environment){
        try (Stream<Path> stream = Files.list(scriptsDir)) {
            stream.filter(Files::isRegularFile)
                    .forEach((p) -> {runScript(p, tusan, environment);});
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /// Queues a script to compile and run on the Tums script thread, after the scripts queued before it, then registers its data. Returns straight away. See [Interpreter](https://wiki.tutla.net/tums/developer/interpreter)
    public static void runScript(Path script, Tusan tusan, MinecraftEnvironment environment){
        Objects.requireNonNull(script, "There is no script to run");
        Objects.requireNonNull(tusan, "A script needs a language to run in");
        synchronized (SCRIPTS) {
            queue(() -> {
                Interpreter interpreter = new Interpreter(tusan);
                try {
                    interpreter.setup(null, null, null, script, environment);
                    interpreter.compile(); // where every script in the dir gets executed
                } finally {
                    if (interpreter.data != null) getRegister().add(interpreter.data);
                }
            });
        }
    }

    private static final int STACK_SIZE = 16 << 20; // bytes. Functions calling functions need a lot of it

    // Scripts load here, one after another, in the order they were queued. A daemon, so it never keeps
    // the game from closing.
    private static final ExecutorService SCRIPTS = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(null, task, "Tums scripts", STACK_SIZE);
        thread.setDaemon(true);
        return thread;
    });

    // How much is queued there. Events that happen before all of it is done go to the end of that queue, so an event
    // fired straight after queuing the scripts (Paper's server_start) still finds their handlers.
    private static int queued = 0;

    // Every event handler runs on a thread of its own. Virtual ones, as there can be thousands waiting at once
    private static final ExecutorService EVENTS = Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("Tums event").factory());

    // only while holding SCRIPTS
    private static void queue(Runnable task){
        queued++;
        SCRIPTS.execute(() -> {
            try {
                task.run();
            } catch (Throwable e){ // an Error too: whatever is wrong with one script, the others go on
                e.printStackTrace();
            } finally {
                synchronized (SCRIPTS) {
                    queued--;
                }
            }
        });
    }

    /// Fires an event: every handler listening to it runs on its own thread with a copy of the given variables, on its own copy of its script, so nothing it does reaches the script, the registry or any other run. Handlers of the same script begin in the order the events were fired. Returns straight away
    public static void executeEvent(String name, HashMap<String, Variable> variables, MinecraftEnvironment env){
        String event = Objects.requireNonNull(name, "An event needs a name").toUpperCase(Locale.ROOT);
        synchronized (SCRIPTS) {
            if (queued == 0) {
                fire(event, variables, env);
            } else {
                HashMap<String, Variable> now = copy(variables); // the caller may change them before it is its turn
                queue(() -> fire(event, now, env));
            }
        }
    }

    private static void fire(String event, HashMap<String, Variable> variables, MinecraftEnvironment env){
        List<Interpreter> handlers = Tums.getRegister().handlers(event);
        if (handlers == null) return; // not an event any script can listen to
        for (Interpreter handler : handlers){
            start(handler, copy(variables), env);
        }
    }

    private static void start(Interpreter handler, HashMap<String, Variable> variables, MinecraftEnvironment env){
        ScriptRun run = handler.data.script.next();
        EVENTS.execute(() -> {
            run.begin();
            try {
                runHandler(handler, variables, env);
            } catch (Throwable e) {
                e.printStackTrace(); // one broken handler does not stop the others
            } finally {
                run.end();
            }
        });
    }

    /// Runs the lines of a script's command like those of an event, with these variables. Returns straight away. Tums does this itself when someone uses the command
    public static void runCommand(Interpreter lines, HashMap<String, Variable> variables, MinecraftEnvironment env){
        start(lines, variables, env);
    }

    @SuppressWarnings("unchecked")
    private static HashMap<String, Variable> copy(HashMap<String, Variable> variables){
        return variables == null ? new HashMap<>() : new HashMap<>((Map<String, Variable>) InterpreterData.copyOf(variables));
    }

    private static void runHandler(Interpreter handler, HashMap<String, Variable> variables, MinecraftEnvironment env){
        Interpreter run = handler.clone(); // tokens of its own
        run.setCompileEnvironment(env);
        run.data = handler.data.copy();    // variables of its own, copied from the script as it loaded
        run.data.vars.putAll(variables);
        run.compile();
    }
}

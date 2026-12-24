package net.tutla.tums.tums.command;

import net.tutla.tums.TumsAPI;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.Variable;
import net.tutla.tums.tusan.interpreter.InterpreterData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * The commands of every script. The game only knows their first words: each loader gives the rest of what is typed to
 * {@link #run} and {@link #complete}, so commands work the same everywhere. A line here is all of it without the slash.
 */
public final class CommandRegistry {
    private final List<ScriptCommand> commands = new CopyOnWriteArrayList<>(); // scripts add to it while the game reads it
    private volatile Runnable changed = () -> {};

    /**
     * What Tab shows.
     *
     * @param start   where in the line the word starts that it replaces
     * @param options what can be there
     */
    public record Completion(int start, List<String> options) {}

    /** @return what is wrong with its name, or null if it was added */
    public synchronized String add(ScriptCommand command) {
        for (ScriptCommand other : commands) {
            if (!other.root().equals(command.root())) continue;
            if (other.side != command.side) {
                return "/" + command.root() + " is a " + (other.side == MinecraftEnvironment.CLIENT ? "client_command" : "command") + " already";
            }
            if (other.words.equals(command.words)) return "A script has made /" + String.join(" ", command.words) + " already";
        }
        commands.add(command);
        changed.run();
        return null;
    }

    /** The first words of the commands of a side */
    public Set<String> roots(MinecraftEnvironment side) {
        Set<String> roots = new LinkedHashSet<>();
        for (ScriptCommand command : commands) {
            if (command.side == side) roots.add(command.root());
        }
        return roots;
    }

    /** Runs this every time a script makes a command, on the thread of that script */
    public void onChange(Runnable listener) {
        changed = listener;
    }

    /** Takes away the server commands that start with this word, with an error for each, as the game has its own */
    public synchronized void taken(String root) {
        for (ScriptCommand command : of(MinecraftEnvironment.SERVER, root)) {
            commands.remove(command);
            command.error("/" + root + " is there already, from the game or from a mod or plugin");
        }
    }

    private List<ScriptCommand> of(MinecraftEnvironment side, String root) {
        return commands.stream().filter(command -> command.side == side && command.root().equals(root)).toList();
    }

    /** Whether someone can use any of the commands that start with this word. @param has whether they have a permission */
    public boolean usable(MinecraftEnvironment side, String root, Predicate<String> has) {
        return of(side, root).stream().anyMatch(command -> usable(command, has));
    }

    private static boolean usable(ScriptCommand command, Predicate<String> has) {
        return command.permission == null || has.test(command.permission);
    }

    /**
     * What Tab shows after a line. Only on the game's thread.
     *
     * @param has whether the one who types it has a permission
     */
    public Completion complete(MinecraftEnvironment side, String typed, Predicate<String> has) {
        CommandLine line = new CommandLine(typed);
        CommandLine.Word last = line.words.getLast();
        int at = line.words.size() - 1;
        Set<String> options = new LinkedHashSet<>();
        if (at > 0) {
            for (ScriptCommand command : of(side, line.words.getFirst().text())) {
                if (!usable(command, has) || !follows(command, line, at)) continue;
                int argument = at - command.words.size();
                if (argument < 0) {
                    String word = command.words.get(at);
                    if (CommandArgument.startsWith(word, last.text())) options.add(word);
                } else if (argument < command.arguments.size()) {
                    CommandArgument now = command.arguments.get(argument);
                    for (String option : now.suggestions(last.text(), command)) {
                        if (option.equals(now.placeholder())) {
                            if (!last.quoted()) options.add(option);
                        } else {
                            options.add(last.quoted() ? CommandLine.quoted(option) : CommandLine.quote(option));
                        }
                    }
                }
            }
        }
        return new Completion(last.start(), List.copyOf(options));
    }

    // whether the first words that are typed, this many at most, are the name of the command
    private static boolean follows(ScriptCommand command, CommandLine line, int count) {
        for (int i = 0; i < Math.min(count, command.words.size()); i++) {
            if (!command.words.get(i).equalsIgnoreCase(line.words.get(i).text())) return false;
        }
        return true;
    }

    /**
     * Runs the command for a line, on a thread of its own. Only on the game's thread.
     *
     * @param has    whether the one who typed it has a permission
     * @param player who typed it, as event_player, or null for the console
     * @return null, or what is wrong with the line, for them to read
     */
    public String run(MinecraftEnvironment side, String typed, Predicate<String> has, Variable player) {
        CommandLine line = new CommandLine(typed.strip());
        List<CommandLine.Word> words = line.finished();
        List<ScriptCommand> all = words.isEmpty() ? List.of() : of(side, words.getFirst().text());
        List<ScriptCommand> usable = all.stream().filter(command -> usable(command, has)).toList();
        if (usable.isEmpty()) return all.isEmpty() ? "There is no such command" : "You do not have permission to use this command";

        // /arena create before an /arena with something to type after it
        List<ScriptCommand> named = usable.stream()
                .filter(command -> command.words.size() <= words.size() && follows(command, line, words.size()))
                .sorted(Comparator.comparingInt((ScriptCommand command) -> command.words.size()).reversed()).toList();
        String wrong = null;
        for (ScriptCommand command : named) {
            try {
                HashMap<String, Variable> variables = read(command, line, words);
                variables.put("event_player", player == null ? new Variable("event_player", null, null) : player);
                TumsAPI.runCommand(command.lines, variables, side);
                return null;
            } catch (IllegalArgumentException e) {
                if (wrong == null) wrong = e.getMessage() + "\nUsage: " + command.usage();
            }
        }
        if (wrong != null) return wrong;
        List<String> usages = new ArrayList<>();
        for (ScriptCommand command : usable) usages.add(command.usage());
        return "Usage: " + String.join("\n", usages);
    }

    private static HashMap<String, Variable> read(ScriptCommand command, CommandLine line, List<CommandLine.Word> words) {
        Map<String, Object> values = new HashMap<>();
        int at = command.words.size();
        for (CommandArgument argument : command.arguments) {
            CommandLine.Word word = at < words.size() ? words.get(at) : null;
            if (word == null || !word.quoted() && word.text().equals(argument.placeholder())) {
                if (argument.required) throw new IllegalArgumentException(argument.name + " is missing");
                values.put(argument.name, InterpreterData.copyOf(argument.fallback));
            } else if (argument.kind == CommandArgument.Kind.TEXT) {
                values.put(argument.name, line.typed.substring(word.start()));
                at = words.size();
            } else {
                if (word.open()) throw new IllegalArgumentException(argument.name + " has no \" at its end");
                values.put(argument.name, argument.read(word.text(), command));
            }
            at++;
        }
        if (at < words.size()) throw new IllegalArgumentException("There is nothing to type for " + words.get(at).text());
        HashMap<String, Variable> variables = new HashMap<>();
        values.forEach((name, value) -> variables.put(name, value instanceof Variable v ? v : new Variable(name, value, null)));
        return variables;
    }
}

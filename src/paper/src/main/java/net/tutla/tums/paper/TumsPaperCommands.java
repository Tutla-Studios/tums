package net.tutla.tums.paper;

import net.tutla.tums.Tums;
import net.tutla.tums.tums.command.CommandRegistry;
import net.tutla.tums.tusan.MinecraftEnvironment;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gives the commands of scripts to the server, which only gets the first word of each: what comes after it is up to
 * {@link CommandRegistry}.
 */
final class TumsPaperCommands {
    private final Plugin plugin;
    private final Map<String, Command> added = new HashMap<>();

    TumsPaperCommands(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Adds the ones scripts have made, now and every time there is another */
    void start() {
        Tums.getCommands().onChange(() -> {
            if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, this::add);
        });
        add();
    }

    void stop() {
        Tums.getCommands().onChange(() -> {});
        CommandMap commands = ServerInternals.commands();
        if (commands != null) added.values().forEach(command -> ServerInternals.removeCommand(commands, command));
        added.clear();
    }

    private void add() {
        CommandMap commands = ServerInternals.commands();
        boolean changed = false;
        for (String name : Tums.getCommands().roots(MinecraftEnvironment.SERVER)) {
            if (added.containsKey(name)) continue;
            if (commands == null) {
                plugin.getLogger().warning("This server has no way to add the command /" + name);
                continue;
            }
            if (commands.getCommand(name) != null) {
                Tums.getCommands().taken(name);
                continue;
            }
            Command command = new ScriptCommands(name);
            commands.register("tums", command);
            added.put(name, command);
            changed = true;
        }
        if (changed) ServerInternals.sendCommands();
    }

    /** All commands that start with one word */
    private static final class ScriptCommands extends Command {
        ScriptCommands(String name) {
            super(name, "A command of a script", "/" + name, List.of());
        }

        @Override
        public boolean testPermissionSilent(CommandSender sender) {
            return Tums.getCommands().usable(MinecraftEnvironment.SERVER, getName(), sender::hasPermission);
        }

        @Override
        @SuppressWarnings("deprecation") // Paper deprecates the text methods Spigot has for ones only it has
        public boolean execute(CommandSender sender, String label, String[] arguments) {
            String wrong = Tums.getCommands().run(MinecraftEnvironment.SERVER, line(arguments), sender::hasPermission,
                    sender instanceof Player player ? PaperEntity.of("event_player", player) : null);
            if (wrong == null) return true;
            for (String line : wrong.split("\n")) sender.sendMessage(ChatColor.RED + line);
            return true;
        }

        @Override
        public List<String> tabComplete(CommandSender sender, String alias, String[] arguments) {
            String line = line(arguments);
            CommandRegistry.Completion found = Tums.getCommands().complete(MinecraftEnvironment.SERVER, line, sender::hasPermission);
            // the server puts these after the last space, which can be in the middle of a text in quotes
            int inside = line.lastIndexOf(' ') + 1 - found.start();
            if (inside <= 0) return found.options();
            String before = line.substring(found.start(), found.start() + inside);
            return found.options().stream().filter(option -> option.regionMatches(true, 0, before, 0, before.length()))
                    .map(option -> option.substring(before.length())).toList();
        }

        private String line(String[] arguments) {
            return arguments.length == 0 ? getName() : getName() + " " + String.join(" ", arguments);
        }
    }
}

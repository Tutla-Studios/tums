package net.tutla.tums.paper;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * What the Bukkit API has no way to ask, or only Paper's part of it. Each has something to fall back on, for a server
 * where it is not there.
 */
final class ServerInternals {
    private ServerInternals() {}

    private static Object call(Object on, String method) throws ReflectiveOperationException {
        Method found = on.getClass().getMethod(method);
        found.setAccessible(true);
        return found.invoke(on);
    }

    /** Whether the server has a command by this name. True if that is not known */
    static boolean hasCommand(String name) {
        CommandMap commands = commands();
        return commands == null || commands.getCommand(name) != null;
    }

    /** Every command there is. Paper has a method for it, Spigot only a map of its own. Null if there is no way to it */
    static CommandMap commands() {
        try {
            return call(Bukkit.getServer(), "getCommandMap") instanceof CommandMap commands ? commands : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Takes a command away again, under each name it has */
    @SuppressWarnings("unchecked")
    static void removeCommand(CommandMap commands, Command command) {
        command.unregister(commands);
        try {
            Map<String, Command> known = (Map<String, Command>) call(commands, "getKnownCommands");
            for (String name : List.copyOf(known.keySet())) {
                if (known.get(name) == command) known.remove(name);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // it stays there, and does nothing
        }
    }

    /** Tells players which commands there are now, so Tab knows them */
    static void sendCommands() {
        try {
            Method sync = Bukkit.getServer().getClass().getDeclaredMethod("syncCommands");
            sync.setAccessible(true);
            sync.invoke(Bukkit.getServer());
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Paper has them already
        }
        Bukkit.getOnlinePlayers().forEach(Player::updateCommands);
    }

    /** Whether it was made invulnerable. Bukkit also says so of a player in the first seconds after joining */
    static boolean invulnerable(Entity entity) {
        try {
            return (boolean) call(call(entity, "getHandle"), "isPermanentlyInvulnerable");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return entity.isInvulnerable();
        }
    }

    /** The lowest and the highest an attribute can be, or null if that is not known */
    static double[] range(Attribute attribute) {
        try {
            Class<?> craft = Class.forName(Bukkit.getServer().getClass().getPackageName() + ".attribute.CraftAttribute");
            Object holder = craft.getMethod("bukkitToMinecraftHolder", Attribute.class).invoke(null, attribute);
            Object own = call(holder, "value");
            Method fit = own.getClass().getMethod("sanitizeValue", double.class);
            return new double[]{(double) fit.invoke(own, -Double.MAX_VALUE), (double) fit.invoke(own, Double.MAX_VALUE)};
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** What a setting of a block can be, or an empty list if that is not known */
    static List<String> values(BlockData data, String setting) {
        try {
            for (Object property : (Collection<?>) call(call(data, "getState"), "getProperties")) {
                if (!setting.equals(call(property, "getName"))) continue;
                Method nameOf = property.getClass().getMethod("getName", Comparable.class);
                List<String> names = new ArrayList<>();
                for (Object value : (Collection<?>) call(property, "getPossibleValues")) names.add(String.valueOf(nameOf.invoke(property, value)));
                return names;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // no list then
        }
        return List.of();
    }

    /** Text with every line of it, which the text methods of Spigot cut off after the first. Only call it on Paper */
    static Component text(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text);
    }
}

package net.tutla.tums.common;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.permissions.PermissionSet;
import net.tutla.tums.Tums;
import net.tutla.tums.common.mixins.CommandBoxAccessor;
import net.tutla.tums.tusan.MinecraftEnvironment;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/** Gives the client commands of scripts to a loader. Only on a game client */
public final class TumsClientCommands {
    private TumsClientCommands() {}

    // the first words of the server's own commands. If one of ours has the same, the server's is the one that runs
    private static Set<String> server = Set.of();

    /** Takes in the commands of the server, whenever it sends them */
    public static void serverHas(ClientboundCommandsPacket packet) {
        server = ((CommandBoxAccessor) SuggestionBox.fromPacket(packet)).tums$dispatcher().getRoot().getChildren().stream()
                .map(CommandNode::getName).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Adds them to the client commands of the loader.
     *
     * @param once whether the loader asks for them only once for each server, before the server has sent its own.
     *             If not, it has to ask again each time the server sends them
     * @param fail shows what is wrong
     */
    public static <S> void add(CommandDispatcher<S> dispatcher, boolean once, BiConsumer<S, Component> fail) {
        for (String name : Tums.getCommands().roots(MinecraftEnvironment.CLIENT)) {
            if (!once && server.contains(name)) continue;
            LiteralArgumentBuilder<S> command = TumsCommands.command(name, TumsCommands.CLIENT_WORDS, MinecraftEnvironment.CLIENT,
                    source -> Minecraft.getInstance().player, fail, source -> PermissionSet.NO_PERMISSIONS);
            // NeoForge only takes permissions here
            dispatcher.register(once ? command.requires(source -> !server.contains(name)) : command);
        }
    }
}

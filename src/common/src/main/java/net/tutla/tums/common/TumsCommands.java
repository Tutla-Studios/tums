package net.tutla.tums.common;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import com.mojang.serialization.MapCodec;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SerializableCustomSuggestion;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.player.Player;
import net.tutla.tums.Tums;
import net.tutla.tums.common.mixins.CommandBoxAccessor;
import net.tutla.tums.tums.command.CommandRegistry;
import net.tutla.tums.tusan.MinecraftEnvironment;
import net.tutla.tums.tusan.Variable;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Gives the commands of scripts to the game. It only gets the first word of each, with everything after it as one text:
 * what that means is up to {@link CommandRegistry}.
 */
public final class TumsCommands {
    private static final String SERVER_WORDS = "arguments";
    /** What the text after a client command is called */
    public static final String CLIENT_WORDS = "words";

    private TumsCommands() {}

    // ---------------------------------------------------------------- server side

    private static Commands known; // where they have been added to. The game makes a new one for /reload

    // what the text after each of them is, as another command could call its own the same
    private static final Set<CommandNode<?>> OURS = Collections.newSetFromMap(new WeakHashMap<>());

    /** Adds the commands there are now, on every tick that this has not happened yet */
    static void tick(MinecraftServer server) {
        if (server.getCommands() == known) return;
        known = server.getCommands();
        add(server);
    }

    static void serverStarted(MinecraftServer server) {
        // a script that is still running can make one later
        Tums.getCommands().onChange(() -> server.execute(() -> add(server)));
        tick(server);
    }

    static void serverStopped() {
        Tums.getCommands().onChange(() -> {});
        known = null;
    }

    private static void add(MinecraftServer server) {
        RootCommandNode<?> parsed = root(server.getCommands().parseBox());
        CommandDispatcher<CommandSourceStack> own = new CommandDispatcher<>();
        for (String name : Tums.getCommands().roots(MinecraftEnvironment.SERVER)) {
            CommandNode<?> there = parsed.getChild(name);
            if (there == null) {
                own.register(command(name));
            } else if (!(there.getChild(SERVER_WORDS) instanceof CommandNode<?> words && ours(words))) {
                Tums.getCommands().taken(name);
            }
        }
        if (own.getRoot().getChildren().isEmpty()) return;
        // the game keeps one tree for running commands and one for Tab, both made from the whole tree at once
        copy(ParseBox.fromFullTree(own), server.getCommands().parseBox());
        copy(SuggestionBox.fromFullTree(own), server.getCommands().suggestionBox());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) server.getCommands().sendCommands(player);
    }

    private static boolean ours(CommandNode<?> words) {
        return OURS.stream().anyMatch(one -> one == words);
    }

    private static RootCommandNode<?> root(CommandBox<?> box) {
        return ((CommandBoxAccessor) box).tums$dispatcher().getRoot();
    }

    @SuppressWarnings({"unchecked", "rawtypes"}) // both are the same kind of box
    private static void copy(CommandBox<?> from, CommandBox<?> to) {
        for (CommandNode command : root(from).getChildren()) {
            OURS.add(command.getChild(SERVER_WORDS));
            ((RootCommandNode) root(to)).addChild(command);
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> command(String name) {
        return command(name, SERVER_WORDS, MinecraftEnvironment.SERVER, CommandSourceStack::getPlayer,
                (source, wrong) -> source.sendFailure(wrong), CommandSourceStack::permissions)
                .requires(Commands.hasPermission(new Usable(name)));
    }

    /** Whether someone can use at least one of the commands that start with this word */
    private record Usable(String name) implements PermissionCheck {
        @Override
        public boolean check(PermissionSet permissions) {
            return Tums.getCommands().usable(MinecraftEnvironment.SERVER, name, permission -> operator(permissions));
        }

        @Override
        public MapCodec<? extends PermissionCheck> codec() {
            return CommandPermissionLevels.LEVEL_GAMEMASTERS.codec(); // only asked for by what writes checks to a file
        }
    }

    // there are no permissions by name here
    private static boolean operator(PermissionSet permissions) {
        return CommandPermissionLevels.LEVEL_GAMEMASTERS.check(permissions);
    }

    // ---------------------------------------------------------------- both sides

    /**
     * A command for the game.
     *
     * @param words       what the text after its name is called
     * @param player      finds who typed it, null for the console
     * @param fail        shows them what is wrong
     * @param permissions what they may do
     */
    public static <S> LiteralArgumentBuilder<S> command(String name, String words, MinecraftEnvironment side, Function<S, Player> player,
                                                       BiConsumer<S, Component> fail, Function<S, PermissionSet> permissions) {
        return LiteralArgumentBuilder.<S>literal(name)
                .executes(context -> run(name, side, context.getSource(), player, fail, permissions))
                .then(RequiredArgumentBuilder.<S, String>argument(words, StringArgument.greedyString())
                        .suggests((side == MinecraftEnvironment.SERVER ? new ServerWords(name) : new ClientWords(name)).toBrigadier())
                        .executes(context -> run(name + " " + StringArgumentType.getString(context, words), side,
                                context.getSource(), player, fail, permissions)));
    }

    private static <S> int run(String line, MinecraftEnvironment side, S source, Function<S, Player> player,
                               BiConsumer<S, Component> fail, Function<S, PermissionSet> permissions) {
        Player by = player.apply(source);
        Variable variable = by == null ? null : TumsCommon.objects().player("event_player", by);
        String wrong = Tums.getCommands().run(side, line, permission -> operator(permissions.apply(source)), variable);
        if (wrong == null) return 1;
        fail.accept(source, Component.literal(wrong));
        return 0;
    }

    /** What Tab shows after a command */
    private static CompletableFuture<Suggestions> complete(String name, MinecraftEnvironment side, SuggestionsBuilder builder, PermissionSet permissions) {
        String before = name + " ";
        CommandRegistry.Completion found = Tums.getCommands().complete(side, before + builder.getRemaining(), permission -> operator(permissions));
        // only the last word is completed
        SuggestionsBuilder last = builder.createOffset(builder.getStart() + found.start() - before.length());
        found.options().forEach(last::suggest);
        return last.buildFuture();
    }

    /** What Tab shows after a command of the server, in the form the game needs to let the client ask the server */
    private record ServerWords(String name) implements ServerOnlyCustomSuggestion {
        @Override
        public CompletableFuture<Suggestions> generate(MinecraftServer server, CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
            return complete(name, MinecraftEnvironment.SERVER, builder, context.getSource().permissions());
        }
    }

    /** What Tab shows after a client command. The other kind is not worked out on the client, and nobody sends this one */
    private record ClientWords(String name) implements SerializableCustomSuggestion {
        private static final Type<ClientWords> TYPE = SerializableCustomSuggestion.singletonType(new ClientWords(""));

        @Override
        public CompletableFuture<Suggestions> generate(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
            return complete(name, MinecraftEnvironment.CLIENT, builder, PermissionSet.NO_PERMISSIONS);
        }

        @Override
        public Type<ClientWords> type() {
            return TYPE;
        }
    }
}

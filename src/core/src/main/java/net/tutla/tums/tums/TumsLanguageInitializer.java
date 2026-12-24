package net.tutla.tums.tums;

import net.tutla.tums.TumsAPI;
import net.tutla.tums.tums.nodes.structure.Command;
import net.tutla.tums.tums.nodes.structure.On;
import net.tutla.tums.tums.nodes.effect.*;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.LexerRule;
import net.tutla.tums.tusan.lexer.util.WordedPattern;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.List;
import java.util.Locale;

public class TumsLanguageInitializer {
    // the words the effects, commands and `loop all players in server` are written with. Reserved, like the names of the effects
    private static final List<TumsTokenType> WORDS = List.of(TumsTokenType.CUSTOM, TumsTokenType.ITEM, TumsTokenType.BLOCK,
            TumsTokenType.ENTITY, TumsTokenType.FROM, TumsTokenType.AT, TumsTokenType.FOR,
            TumsTokenType.FORWARD, TumsTokenType.BACKWARD, TumsTokenType.LEFT, TumsTokenType.RIGHT,
            TumsTokenType.TEXTURE, TumsTokenType.MODEL,
            TumsTokenType.PLAYERS, TumsTokenType.SERVER, TumsTokenType.PERMISSION);

    // the types only an argument of a command can have. STRING, NUMBER and BOOL are types already
    private static final List<String> ARGUMENT_TYPES = List.of("TEXT", "PLAYER", "ITEM", "BLOCK", "ENTITY", "EFFECT",
            "ENCHANTMENT", "GAMEMODE", "WORLD");

    public static void init(){
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(PrebuiltTusanTokenType.ON, WordedPattern.makeOneWordPattern("on"))
                        .setGroup(PrebuiltTusanTokenGroup.STRUCTURE));
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(TumsTokenType.WAIT, WordedPattern.makeOneWordPattern("wait"))
                        .setGroup(PrebuiltTusanTokenGroup.EFFECT));

        TumsAPI.getGlobalTusan().linkNodeToStatement(PrebuiltTusanTokenType.ON, On.class);
        TumsAPI.getGlobalTusan().linkNodeToStatement(TumsTokenType.WAIT, Wait.class);

        for (TumsTokenType type : List.of(TumsTokenType.COMMAND, TumsTokenType.CLIENT_COMMAND)) {
            rule(type, PrebuiltTusanTokenGroup.STRUCTURE);
            TumsAPI.getGlobalTusan().linkNodeToStatement(type, Command.class);
        }
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(TumsTokenType.ARGUMENT_TYPE, WordedPattern.makeWordedPattern(ARGUMENT_TYPES))
                        .setGroup(PrebuiltTusanTokenGroup.TYPE));

        // ITEM_DIAMOND, EFFECT_SPEED...
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(PrebuiltTusanTokenType.CONSTANT, GameConstants.pattern()));

        // effects for both
        effect(TumsTokenType.SEND, Send.class);
        effect(TumsTokenType.MOVE, Move.class);
        effect(TumsTokenType.CREATE, Create.class);
        for (TumsTokenType word : WORDS) rule(word, PrebuiltTusanTokenGroup.KEYWORD);

        // server effects
        effect(TumsTokenType.CHANGE, Change.class);
        effect(TumsTokenType.PLACE, Place.class);
        effect(TumsTokenType.SPAWN, Spawn.class);
        effect(TumsTokenType.TITLE, Title.class);
        effect(TumsTokenType.ACTIONBAR, Actionbar.class);
        effect(TumsTokenType.TELEPORT, Teleport.class);
        effect(TumsTokenType.GIVE, Give.class);
        effect(TumsTokenType.HEAL, Heal.class);
        effect(TumsTokenType.DAMAGE, Damage.class);
        effect(TumsTokenType.KILL, Kill.class);
        effect(TumsTokenType.GAMEMODE, Gamemode.class);
        effect(TumsTokenType.KICK, Kick.class);
        effect(TumsTokenType.RUN_COMMAND, RunCommand.class);

        // client effects
        effect(TumsTokenType.SHOW, Show.class);
        effect(TumsTokenType.TOAST, Toast.class);
        effect(TumsTokenType.PLAY_SOUND, PlaySound.class);
        effect(TumsTokenType.COPY, Copy.class);
        effect(TumsTokenType.LOOK, Look.class);
        effect(TumsTokenType.SELECT_SLOT, SelectSlot.class);
        effect(TumsTokenType.SWING, Swing.class);
    }

    // an effect written as its token's name in lower case, like play_sound
    private static void effect(TumsTokenType type, Class<? extends Node> node){
        rule(type, PrebuiltTusanTokenGroup.EFFECT);
        TumsAPI.getGlobalTusan().linkNodeToStatement(type, node);
    }

    private static void rule(TumsTokenType type, PrebuiltTusanTokenGroup group){
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(type, WordedPattern.makeOneWordPattern(type.name().toLowerCase(Locale.ROOT)))
                        .setGroup(group));
    }
}

// emptiness....
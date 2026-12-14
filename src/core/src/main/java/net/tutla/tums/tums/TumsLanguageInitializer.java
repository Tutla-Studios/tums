package net.tutla.tums.tums;

import net.tutla.tums.TumsAPI;
import net.tutla.tums.tums.nodes.structure.On;
import net.tutla.tums.tums.nodes.effect.*;
import net.tutla.tums.tusan.node.Node;
import net.tutla.tums.tusan.lexer.LexerRule;
import net.tutla.tums.tusan.lexer.util.WordedPattern;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenGroup;
import net.tutla.tums.tusan.lexer.util.prebuilt.PrebuiltTusanTokenType;

import java.util.Locale;

public class TumsLanguageInitializer {
    public static void init(){
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(PrebuiltTusanTokenType.ON, WordedPattern.makeOneWordPattern("on"))
                        .setGroup(PrebuiltTusanTokenGroup.STRUCTURE));
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(TumsTokenType.WAIT, WordedPattern.makeOneWordPattern("wait"))
                        .setGroup(PrebuiltTusanTokenGroup.EFFECT));

        TumsAPI.getGlobalTusan().linkNodeToStatement(PrebuiltTusanTokenType.ON, On.class);
        TumsAPI.getGlobalTusan().linkNodeToStatement(TumsTokenType.WAIT, Wait.class);

        // ITEM_DIAMOND, EFFECT_SPEED...
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(PrebuiltTusanTokenType.CONSTANT, GameConstants.pattern()));

        // server effects
        effect(TumsTokenType.CHANGE, Change.class);
        effect(TumsTokenType.SEND, Send.class);
        effect(TumsTokenType.BROADCAST, Broadcast.class);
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
        effect(TumsTokenType.SAY, Say.class);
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
        TumsAPI.getGlobalTusan().registerLexerRule(
                new LexerRule(type, WordedPattern.makeOneWordPattern(type.name().toLowerCase(Locale.ROOT)))
                        .setGroup(PrebuiltTusanTokenGroup.EFFECT));
        TumsAPI.getGlobalTusan().linkNodeToStatement(type, node);
    }
}

// emptiness....
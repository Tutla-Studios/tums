package net.tutla.tums.tums;

import net.tutla.tums.tusan.lexer.TokenType;

public enum TumsTokenType implements TokenType {
    WAIT,
    HELLO,

    // server effects
    CHANGE,
    SEND,
    BROADCAST,
    TITLE,
    ACTIONBAR,
    TELEPORT,
    GIVE,
    HEAL,
    DAMAGE,
    KILL,
    GAMEMODE,
    KICK,
    RUN_COMMAND,

    // client effects
    SAY,
    SHOW,
    TOAST,
    PLAY_SOUND,
    COPY,
    LOOK,
    SELECT_SLOT,
    SWING,
}

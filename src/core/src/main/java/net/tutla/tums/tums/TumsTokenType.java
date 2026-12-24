package net.tutla.tums.tums;

import net.tutla.tums.tusan.lexer.TokenType;

public enum TumsTokenType implements TokenType {
    WAIT,
    HELLO,

    // effects for both
    SEND,
    MOVE,
    CREATE,

    // server effects
    CHANGE,
    PLACE,
    SPAWN,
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
    SHOW,
    TOAST,
    PLAY_SOUND,
    COPY,
    LOOK,
    SELECT_SLOT,
    SWING,

    // words in the effects above
    CUSTOM,
    ITEM,
    BLOCK,
    ENTITY,
    FROM,
    AT,
    FOR,
    FORWARD,
    BACKWARD,
    LEFT,
    RIGHT,
    TEXTURE,
    MODEL,

    // words of loop all players in server
    PLAYERS,
    SERVER,

    // commands
    COMMAND,
    CLIENT_COMMAND,
    PERMISSION,
    ARGUMENT_TYPE, // the types only an argument of a command can have
}

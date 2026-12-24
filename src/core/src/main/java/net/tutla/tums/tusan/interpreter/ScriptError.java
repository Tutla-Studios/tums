package net.tutla.tums.tusan.interpreter;

/// When something is wrong Tums prints an error to the console, with its name, what is wrong, the code around it with arrows under the place, and sometimes a note on how to fix it:
///
/// ```
/// ================ ERROR ================
/// UnknownEffect : There is no effect called prnt
/// ============== POSITION ===============
///  prnt "x" 		<----- prnt
/// ^^^^^     
/// ================ NOTES ================
/// Did you mean print?
/// =======================================
/// ```
///
/// The script stops right there. What ran before it stays done, and events above that line still work. In an event only that run of it stops. Nothing in a script can catch an error.
///
/// Except for characters that mean nothing, an error is only found once that line runs, so a mistake inside an event shows up the first time the event happens.
///
/// ## Writing
///
/// ### SyntaxError
/// Something is not written the way it should be: a function without `:`, `break` outside of a loop, or an effect with a missing or wrong part, like `send` without `to` on the server. Also a text without its last quote, and an `if` or a loop without `end`.
///
/// ### UnexpectedToken
/// Another word or sign was expected here. Often a forgotten `then`, `do`, `end` or `to`, or a `)` too few. Also a character that means nothing outside of quotes, like `é` or `$`.
///
/// ### UnfinishedExpression
/// The script ends in the middle of a line.
///
/// ### ReservedWord
/// A word the language uses itself is used as a name, or as a value: `set title to 5`. Pick a longer one, like `my_title`. [All of them](https://wiki.tutla.net/tums/reference/words)
///
/// ### UnknownEffect
/// A line starts with something that is not an effect. It may be misspelled, or be a variable that needs `set` in front.
///
/// ### InvalidFactor
/// There should be a value here, but there is something else, or nothing at all.
///
/// ### InvalidList
/// A list with a comma or a `]` missing.
///
/// ### InvalidTSON
/// A TSON whose names are not words or text in quotes, like `{1: 2}`.
///
/// ### InvalidType
/// The type after a parameter is not one of `NUMBER`, `STRING`, `BOOL`, `NOTHING`, `LIST`, `TSON` and `ANY`. Or the type of an argument is not one a [command](https://wiki.tutla.net/tums/scripting/commands) has.
///
/// ### InvalidComparison
/// A comparison the language does not know. The usual ones never give this.
///
/// ## Names and values
///
/// ### UndefinedVariable
/// The variable was never set, or not yet, or only inside of a function.
///
/// ### UndefinedName
/// The game has nothing by this name, like `ITEM_DIAMNOD`.
///
/// ### NoEventImplementation
/// `on` with an event that nothing listens for. The usual ones never give this.
///
/// ### TypeError
/// A value of the wrong kind: `"a" + 5`, a condition that is not `true` or `false`, text where an effect needs a number, or a function called with the wrong arguments.
///
/// ### OutOfBoundsException
/// The list, TSON or text has no item that far: `3rd item in [1, 2]`.
///
/// ### ZeroDivisionError
/// Something is divided by 0, also by `%` or as in `0 ^ -1`.
///
/// ### RecursionError
/// Functions call each other too deep, mostly one that calls itself and never stops.
///
/// ### MemoryError
/// The script makes more than fits in the memory of the game.
///
/// ### TusanError
/// A loop over something that is not a list, a TSON or text.
///
/// ## In the game
///
/// ### EffectError
/// The game could not do it: the player is not online, there is no item by that name, a property can only be read, or its value is too high. It says which. It is also given if the game does not respond in 10 seconds.
///
/// ### NoServer
/// A server effect, or `loop all players in server` in a server event, while no server runs here: before `server_start`, or in your own game while you are not in a singleplayer world.
///
/// ### NoClient
/// A client effect or a `client_command` on a server.
///
/// ### CommandError
/// A `command` or `client_command` has a name that the game, a mod, a plugin or a script already has.
///
/// ### CustomContentError
/// `create custom` could not add it: the script is on Spigot/Paper, the game was not restarted since, the thing it is made `from` does not fit, or its `texture` or `model` cannot be used. It says which.
///
/// @tums.title Errors
/// @tums.summary What every error means
public class ScriptError extends RuntimeException {
    public final String name;

    public ScriptError(String name, String detail) {
        super(name + " : " + detail, null, false, false);
        this.name = name;
    }
}

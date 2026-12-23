package net.tutla.tums.tusan;

import net.tutla.tums.tusan.interpreter.Interpreter;
import net.tutla.tums.tusan.interpreter.TokenManager;
import net.tutla.tums.tusan.lang.Tusan;
import net.tutla.tums.tusan.lexer.Token;

/// A node gets everything it needs from its `TusanContext`: the interpreter that runs the script, the current token, and the side the script runs on.
///
/// <!-- methods -->
///
/// ## Fields
///
/// <!-- fields -->
///
/// ## Your own context
///
/// If you run the scripts yourself, you can give your nodes more to work with by extending it:
///
/// ```java
/// public class CustomContext extends TusanContext {
///     public CustomContext(Interpreter interpreter) {
///         super(interpreter);
///     }
///
///     public Minecraft getClient() {
///         return Minecraft.getInstance();
///     }
/// }
/// ```
///
/// Set it with `interpreter.setContext(new CustomContext(interpreter))` before you call `interpreter.compile()`. Your nodes can then cast their `ctx` to it.
///
/// The scripts Tums runs, events and function calls always have the default one, so this does not work for effects you add to the global language.
///
/// @tums.title TusanContext
/// @tums.summary What a node knows about the script it runs in
public class TusanContext {
    /// The interpreter this context belongs to
    public Interpreter interpreter;
    /// The interpreter's token manager, read about it in [Parsing](https://wiki.tutla.net/tums/developer/node/parsing)
    public TokenManager tokenContext;
    /// Whether this context is running a function's body. Always `false` in the default one, use `interpreter.isFunction`
    public boolean isFunction;

    /// The environment the script is executing in, `SERVER` by default
    public MinecraftEnvironment environment = MinecraftEnvironment.SERVER;

    /// Creates a context for an interpreter
    public TusanContext(Interpreter interpreter){
        this.interpreter = interpreter;
        this.tokenContext = interpreter.tokenManager;
    }

    // helpers

    /// Gets the current token
    public Token getCurrentToken(){
        return interpreter.currentToken;
    }

    /// Returns current position
    public int getPos(){
        return interpreter.pos;
    }

    /// Gets next token without consuming it
    public Token getNextToken(){
        return tokenContext.getNextToken();
    }

    /// Returns the next token and consumes it
    public Token nextToken(){
        return tokenContext.nextToken();
    }

    /// Returns current [interpreter](https://wiki.tutla.net/tums/developer/interpreter)
    public Interpreter getInterpreter(){
        return interpreter;
    }

    /// Returns the current language
    public Tusan getTusan(){
        return interpreter.getTusan();
    }

    /// Sets the environment the script is executing in
    public void setEnvironment(MinecraftEnvironment env){
        this.environment = env;
    }

    /// Returns the current environment of where the script is executing -> `CLIENT|SERVER`
    public MinecraftEnvironment getEnvironment(){
        return environment;
    }
}
